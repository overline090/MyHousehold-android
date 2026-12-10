package org.myhousehold.core

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

/**
 * Où en est une tâche longue — un chantier de plusieurs jours. Dérivé,
 * jamais stocké, comme côté serveur : il dépend du jour qu'il est.
 */
enum class EtatLongue {
    /** Sa date de début n'est pas arrivée. */
    PAS_COMMENCEE,
    EN_COURS,

    /** Moins de [JOURS_AVANT_LIMITE] jours avant sa date limite. */
    BIENTOT,

    /** Sa date limite est passée et elle n'est pas terminée. */
    EN_RETARD,
    TERMINEE,
}

/** Comme pour une ponctuelle : orange une semaine avant la date limite. */
const val JOURS_AVANT_LIMITE = 7

data class EtatTacheLongue(
    val etat: EtatLongue,
    /** Jours avant la date limite (négatif : en retard). Null sans date limite. */
    val joursRestants: Int?,
)

fun etatLongue(debut: LocalDate?, dateLimite: LocalDate?, termineeLe: Instant?, aujourdHui: LocalDate): EtatTacheLongue {
    val restants = dateLimite?.let { aujourdHui.daysUntil(it) }
    val etat = when {
        termineeLe != null -> EtatLongue.TERMINEE
        debut != null && debut > aujourdHui -> EtatLongue.PAS_COMMENCEE
        restants != null && restants < 0 -> EtatLongue.EN_RETARD
        restants != null && restants <= JOURS_AVANT_LIMITE -> EtatLongue.BIENTOT
        else -> EtatLongue.EN_COURS
    }
    return EtatTacheLongue(etat, restants)
}

/** Les jours, au fuseau du foyer, où quelqu'un y a travaillé — une fois chacun, triés. */
fun joursTravailles(saisies: List<Occurrence>, fuseau: TimeZone): List<LocalDate> =
    saisies
        .filter { it.etat == EtatOccurrence.FAITE }
        .mapNotNull { it.faiteLe?.toLocalDateTime(fuseau)?.date }
        .distinct()
        .sorted()

/** Ma saisie du jour : « Fait aujourd'hui » se fait une fois par personne et par jour. */
fun saisieDuJour(saisies: List<Occurrence>, moi: String?, aujourdHui: LocalDate, fuseau: TimeZone): Occurrence? =
    saisies.firstOrNull {
        it.etat == EtatOccurrence.FAITE && it.faiteParId == moi && it.faiteLe?.toLocalDateTime(fuseau)?.date == aujourdHui
    }
