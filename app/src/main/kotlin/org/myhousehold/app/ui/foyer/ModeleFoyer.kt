package org.myhousehold.app.ui.foyer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.myhousehold.app.donnees.BaseLocale
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.DepotInvitations
import org.myhousehold.app.donnees.InvitationImpossible
import org.myhousehold.core.Droit
import org.myhousehold.core.Foyer
import org.myhousehold.core.Invitation
import org.myhousehold.core.Membre
import org.myhousehold.core.StatutProposable

data class EtatFoyer(
    val chargement: Boolean = true,
    val foyer: Foyer? = null,
    val membres: List<Membre> = emptyList(),
    /** Nombre de tâches faites sur trente jours, par membre. */
    val contributions: Map<String, Int> = emptyMap(),
    /** Le « + » : un foyer local l'a aussi, pour dire qu'il faut un serveur. */
    val peutAjouter: Boolean = false,
    val peutInviter: Boolean = false,
)

/** Ce qui vient du serveur, en direct : rien n'en est gardé hors ligne. */
data class EtatInvitations(
    val invitations: List<Invitation> = emptyList(),
    val statuts: List<StatutProposable> = emptyList(),
    val enCours: Boolean = false,
    val erreur: String? = null,
)

class ModeleFoyer(
    depot: DepotFoyer,
    base: BaseLocale,
    private val depotInvitations: DepotInvitations,
) : ViewModel() {

    private val depuis = System.currentTimeMillis() - JOURS * 24L * 3600 * 1000

    val etat: StateFlow<EtatFoyer> = combine(
        depot.foyer,
        depot.membres,
        base.occurrences().fluxDesContributions(depuis),
        depot.moi,
    ) { foyer, membres, contributions, moi ->
        val local = foyer?.local != false
        // Sur un foyer local, on est seul et administrateur : le « + » dit qu'il faut un serveur.
        val gere = moi?.statut?.permet(Droit.GERER_LES_MEMBRES) ?: local
        EtatFoyer(
            chargement = false,
            foyer = foyer,
            membres = membres,
            contributions = contributions.associate { it.membreId to it.combien },
            peutAjouter = foyer != null && gere,
            peutInviter = foyer != null && !local && gere,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EtatFoyer())

    private val _invitations = MutableStateFlow(EtatInvitations())
    val invitations: StateFlow<EtatInvitations> = _invitations.asStateFlow()

    /** Les invitations en cours, relues à chaque ouverture de l'écran. */
    fun rafraichir() = executer { _invitations.update { it.copy(invitations = depotInvitations.enCours()) } }

    /** Les statuts proposés, à l'ouverture de la feuille « Ajouter quelqu'un ». */
    fun chargerStatuts() = executer { _invitations.update { it.copy(statuts = depotInvitations.statuts()) } }

    fun creer(statutId: String, onCree: (Invitation) -> Unit) = executer {
        val invitation = depotInvitations.creer(statutId)
        _invitations.update { it.copy(invitations = listOf(invitation) + it.invitations) }
        onCree(invitation)
    }

    fun annuler(id: String) = executer {
        depotInvitations.annuler(id)
        _invitations.update { e -> e.copy(invitations = e.invitations.filterNot { it.id == id }) }
    }

    fun oublierErreur() = _invitations.update { it.copy(erreur = null) }

    fun invitation(id: String): Invitation? = _invitations.value.invitations.firstOrNull { it.id == id }

    fun lienQr(code: String): String? = depotInvitations.lienQr(code)

    fun adresseDuServeur(): String? = depotInvitations.adresse()

    private fun executer(action: suspend () -> Unit) {
        _invitations.update { it.copy(enCours = true, erreur = null) }
        viewModelScope.launch {
            try {
                action()
                _invitations.update { it.copy(enCours = false) }
            } catch (e: InvitationImpossible) {
                _invitations.update { it.copy(enCours = false, erreur = e.message) }
            }
        }
    }

    companion object {
        private const val JOURS = 30

        fun fabrique(depot: DepotFoyer, base: BaseLocale, invitations: DepotInvitations): ViewModelProvider.Factory =
            viewModelFactory { initializer { ModeleFoyer(depot, base, invitations) } }
    }
}
