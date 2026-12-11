package org.myhousehold.app.ui.accueil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.OccurrenceAffichee
import org.myhousehold.app.donnees.PreferencesApp
import org.myhousehold.app.donnees.TacheAffichee
import org.myhousehold.core.EtatDeFond
import org.myhousehold.core.EtatLongue
import org.myhousehold.core.EtatOccurrence
import org.myhousehold.core.Membre
import org.myhousehold.core.RendezVous
import org.myhousehold.core.SorteDeTache
import org.myhousehold.core.Tache

/**
 * Ce que l'accueil affiche, dans l'ordre où il l'affiche : d'abord ce
 * qui est en retard, puis ce qui est à moi aujourd'hui, puis la semaine
 * qui vient.
 */
data class EtatAccueil(
    val chargement: Boolean = true,
    val moi: Membre? = null,
    val enRetard: List<OccurrenceAffichee> = emptyList(),
    val tachesDeFondEnRetard: List<TacheAffichee> = emptyList(),
    val mesTachesDuJour: List<OccurrenceAffichee> = emptyList(),
    val pourLesAutres: List<OccurrenceAffichee> = emptyList(),
    val rendezVousDeLaSemaine: List<RendezVous> = emptyList(),
    /** Mes tâches des prochains jours, jusqu'à l'horizon réglé ; vide si « Non ». */
    val aVenir: List<OccurrenceAffichee> = emptyList(),
    val joursAVenir: Int = 0,
    val aSurveiller: List<TacheAffichee> = emptyList(),
    /** Les tâches longues commencées et pas terminées : la plus pressée d'abord. */
    val enCours: List<TacheAffichee> = emptyList(),
    /** Mes tâches récurrentes du jour, quand le réglage les ôte de l'accueil. */
    val recurrentesMasquees: Int = 0,
    /** Réglage : chaque section rangée par groupe. */
    val parGroupe: Boolean = false,
) {
    val toutEstFait: Boolean
        get() = enRetard.isEmpty() && tachesDeFondEnRetard.isEmpty() && enCours.isEmpty() &&
            recurrentesMasquees == 0 &&
            mesTachesDuJour.none { it.occurrence.etat == EtatOccurrence.A_FAIRE }
}

class ModeleAccueil(private val depot: DepotFoyer, preferences: PreferencesApp) : ViewModel() {

    private val aujourdHui: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val finDeSemaine: LocalDate = aujourdHui.plus(DatePeriod(days = 7))

    val etat: StateFlow<EtatAccueil> = combine(
        // Jusqu'à l'horizon le plus lointain qu'on peut régler : changer de
        // réglage ne relit pas la base.
        depot.occurrencesDe(aujourdHui.minusJours(JOURS_DE_RETARD), aujourdHui.plus(DatePeriod(days = HORIZON_MAX))),
        depot.taches(aujourdHui),
        depot.moi,
        depot.rendezVous(
            aujourdHui.atStartOfDayIn(TimeZone.currentSystemDefault()),
            finDeSemaine.atStartOfDayIn(TimeZone.currentSystemDefault()),
        ),
        combine(preferences.joursAVenir, preferences.recurrentesAccueil, preferences.tachesParGroupe, ::Triple),
    ) { toutes, taches, moi, rendezVous, (joursAVenir, avecRecurrentes, parGroupe) ->
        // Masquées, les récurrentes quittent l'accueil, en retard compris.
        // Elles restent dans Tâches, et leurs rappels sonnent toujours.
        val recurrente = { o: OccurrenceAffichee -> o.tache.sorte == SorteDeTache.RECURRENTE }
        val occurrences = if (avecRecurrentes) toutes else toutes.filterNot(recurrente)
        val pourMoi = { o: OccurrenceAffichee -> o.occurrence.assigneId == null || o.occurrence.assigneId == moi?.id }
        val enRetard = occurrences.filter {
            it.occurrence.etat == EtatOccurrence.A_FAIRE &&
                it.occurrence.jour != null && it.occurrence.jour!! < aujourdHui
        }

        val duJour = occurrences.filter { it.occurrence.jour == aujourdHui }
        val horizon = aujourdHui.plus(DatePeriod(days = joursAVenir))
        val aVenir = occurrences.filter { ligne ->
            val jour = ligne.occurrence.jour
            jour != null && jour > aujourdHui && jour <= horizon &&
                ligne.occurrence.etat != EtatOccurrence.PASSEE &&
                (ligne.occurrence.assigneId == null || ligne.occurrence.assigneId == moi?.id)
        }.sortedWith(compareBy({ it.occurrence.jour }, { it.tache.heure }, { it.tache.titre }))
        val deFond = taches.filter { it.tache.sorte == SorteDeTache.DE_FOND }
        val urgence = listOf(EtatLongue.EN_RETARD, EtatLongue.BIENTOT, EtatLongue.EN_COURS)
        val enCours = taches
            .filter { it.tache.sorte == SorteDeTache.LONGUE && it.etatLongue?.etat in urgence }
            .sortedWith(
                compareBy<TacheAffichee>({ urgence.indexOf(it.etatLongue?.etat) }, { it.tache.dateLimite ?: LocalDate(9999, 12, 31) })
                    .thenBy { it.tache.titre },
            )

        EtatAccueil(
            chargement = false,
            moi = moi,
            enRetard = enRetard,
            tachesDeFondEnRetard = deFond.filter { it.etatDeFond?.etat == EtatDeFond.EN_RETARD },
            // « Mes tâches » comprend ce qui n'est assigné à personne :
            // une tâche ouverte à tous est à tout le monde, donc à moi.
            mesTachesDuJour = duJour.filter {
                it.occurrence.assigneId == null || it.occurrence.assigneId == moi?.id
            },
            pourLesAutres = duJour.filter {
                it.occurrence.assigneId != null && it.occurrence.assigneId != moi?.id
            },
            rendezVousDeLaSemaine = rendezVous,
            aVenir = aVenir,
            joursAVenir = joursAVenir,
            aSurveiller = deFond.filter { it.etatDeFond?.etat == EtatDeFond.BIENTOT },
            enCours = enCours,
            parGroupe = parGroupe,
            recurrentesMasquees = if (avecRecurrentes) {
                0
            } else {
                toutes.count {
                    recurrente(it) && it.occurrence.jour == aujourdHui && pourMoi(it) &&
                        it.occurrence.etat != EtatOccurrence.PASSEE
                }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EtatAccueil())

    fun cocher(occurrenceId: String) {
        viewModelScope.launch { depot.cocher(occurrenceId) }
    }

    fun decocher(occurrenceId: String) {
        viewModelScope.launch { depot.decocher(occurrenceId) }
    }

    /** « Fait aujourd'hui » d'une tâche longue, ou l'annuler. */
    fun avancer(affichee: TacheAffichee) {
        viewModelScope.launch {
            val mien = affichee.monJour
            if (mien != null) depot.decocher(mien.id) else depot.noterUnJour(affichee.tache.id, null)
        }
    }

    fun faireTacheDeFond(tacheId: String) {
        viewModelScope.launch { depot.faireTacheDeFond(tacheId) }
    }

    fun ajouterTache(tache: Tache) {
        viewModelScope.launch { depot.enregistrer(tache) }
    }

    /** Un rendez-vous ajouté depuis l'accueil concerne d'abord celui qui l'ajoute. */
    fun ajouterRendezVous(rendezVous: RendezVous) {
        viewModelScope.launch {
            val moi = depot.monCompte()
            depot.enregistrerRendezVous(rendezVous.copy(participants = listOfNotNull(moi?.id)))
        }
    }

    companion object {
        /** Ce qui traîne depuis plus longtemps n'encombre pas l'accueil. */
        private const val JOURS_DE_RETARD = 30

        /** Le plus lointain des horizons proposés dans les réglages. */
        private const val HORIZON_MAX = 30

        fun fabrique(depot: DepotFoyer, preferences: PreferencesApp): ViewModelProvider.Factory = viewModelFactory {
            initializer { ModeleAccueil(depot, preferences) }
        }
    }
}

private fun LocalDate.minusJours(jours: Int): LocalDate = plus(DatePeriod(days = -jours))
