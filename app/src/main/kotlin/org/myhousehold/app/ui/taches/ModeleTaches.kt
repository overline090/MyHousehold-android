package org.myhousehold.app.ui.taches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.TacheAffichee
import org.myhousehold.core.Avancement
import org.myhousehold.core.EtatDeFond
import org.myhousehold.core.GroupeDeTaches
import org.myhousehold.core.SorteDeTache

/** Le même écran, cinq façons de le regarder. */
enum class FiltreTaches(val libelle: String) {
    TOUT("Tout"),
    A_FAIRE("À faire"),
    FAITES("Faites"),
    RECURRENTES("Récurrentes"),
    DE_FOND("De fond"),
    PONCTUELLES("Ponctuelles"),
    LONGUES("Longues"),
    GROUPES("Groupes"),
    TERMINEES("Terminées"),
}

data class EtatTaches(
    val chargement: Boolean = true,
    val filtre: FiltreTaches = FiltreTaches.TOUT,
    val taches: List<TacheAffichee> = emptyList(),
    val groupes: List<GroupeDeTaches> = emptyList(),
    /** Combien de tâches dans chaque groupe, terminées comprises, quel que soit le filtre. */
    val parGroupe: Map<String, Int> = emptyMap(),
)

class ModeleTaches(private val depot: DepotFoyer) : ViewModel() {

    private val filtre = MutableStateFlow(FiltreTaches.TOUT)

    val etat: StateFlow<EtatTaches> = combine(
        depot.taches(Clock.System.todayIn(TimeZone.currentSystemDefault())),
        depot.groupes,
        filtre,
    ) { taches, groupes, filtreCourant ->
        EtatTaches(
            chargement = false,
            filtre = filtreCourant,
            taches = taches.filter { affichee ->
                // Une tâche longue terminée quitte la liste ; elle se retrouve sous « Terminées ».
                val terminee = affichee.tache.termineeLe != null
                if (filtreCourant == FiltreTaches.TERMINEES) return@filter terminee
                if (terminee) return@filter false
                when (filtreCourant) {
                    FiltreTaches.TOUT, FiltreTaches.GROUPES -> true
                    FiltreTaches.A_FAIRE -> affichee.avancement is Avancement.AFaire ||
                        affichee.avancement is Avancement.SansDate ||
                        affichee.etatDeFond?.etat == EtatDeFond.EN_RETARD ||
                        (affichee.peutAvancer && affichee.monJour == null)
                    FiltreTaches.FAITES -> affichee.avancement is Avancement.Faite || affichee.monJour != null
                    FiltreTaches.RECURRENTES -> affichee.tache.sorte == SorteDeTache.RECURRENTE
                    FiltreTaches.DE_FOND -> affichee.tache.sorte == SorteDeTache.DE_FOND
                    FiltreTaches.PONCTUELLES -> affichee.tache.sorte == SorteDeTache.PONCTUELLE
                    FiltreTaches.LONGUES -> affichee.tache.sorte == SorteDeTache.LONGUE
                    FiltreTaches.TERMINEES -> terminee
                }
            },
            groupes = groupes,
            parGroupe = taches.mapNotNull { it.tache.groupeId }.groupingBy { it }.eachCount(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EtatTaches())

    fun filtrer(nouveau: FiltreTaches) {
        filtre.value = nouveau
    }

    /** « Fait aujourd'hui » sur une tâche longue ; un nouvel appui l'annule. */
    fun avancer(affichee: TacheAffichee) {
        viewModelScope.launch {
            val mien = affichee.monJour
            if (mien != null) depot.decocher(mien.id) else depot.noterUnJour(affichee.tache.id, null)
        }
    }

    fun faireTacheDeFond(tacheId: String) {
        viewModelScope.launch { depot.faireTacheDeFond(tacheId) }
    }

    /** Le rond de la liste : valider ce qui est à faire, ou annuler une validation faite par erreur. */
    fun basculer(affichee: TacheAffichee) {
        viewModelScope.launch {
            when (val a = affichee.avancement) {
                is Avancement.AFaire -> depot.cocher(a.occurrenceId)
                is Avancement.SansDate -> depot.cocher(a.occurrenceId)
                is Avancement.Faite -> depot.decocher(a.occurrenceId)
                else -> when (affichee.tache.sorte) {
                    SorteDeTache.DE_FOND -> depot.faireTacheDeFond(affichee.tache.id)
                    SorteDeTache.LONGUE -> affichee.monJour?.let { depot.decocher(it.id) } ?: depot.noterUnJour(affichee.tache.id, null)
                    else -> Unit
                }
            }
        }
    }

    fun supprimer(tacheId: String) {
        viewModelScope.launch { depot.supprimerTache(tacheId) }
    }

    fun enregistrerGroupe(groupe: GroupeDeTaches) {
        viewModelScope.launch { depot.enregistrerGroupe(groupe) }
    }

    /** Ses tâches restent, sans groupe. */
    fun supprimerGroupe(groupeId: String) {
        viewModelScope.launch { depot.supprimerGroupe(groupeId) }
    }

    /** Monter (-1) ou descendre (+1) un groupe : les positions se renumérotent. */
    fun deplacerGroupe(groupe: GroupeDeTaches, sens: Int) {
        val liste = etat.value.groupes.toMutableList()
        val i = liste.indexOfFirst { it.id == groupe.id }
        val j = i + sens
        if (i < 0 || j !in liste.indices) return
        liste.add(j, liste.removeAt(i))
        viewModelScope.launch {
            liste.forEachIndexed { position, g ->
                if (g.position != position) depot.enregistrerGroupe(g.copy(position = position))
            }
        }
    }

    companion object {
        fun fabrique(depot: DepotFoyer): ViewModelProvider.Factory = viewModelFactory {
            initializer { ModeleTaches(depot) }
        }
    }
}
