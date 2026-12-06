package org.myhousehold.core

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Une invitation en cours : un code que la personne invitée tape (ou
 * scanne) en créant son compte. Le statut est celui qu'elle aura.
 */
data class Invitation(
    val id: String,
    val code: String,
    val statutNom: String,
    val expireLe: Instant,
    val utilisee: Int,
    val maximum: Int,
)

/** Un statut qu'on peut donner à la personne invitée, avec ce qu'il permet en quelques mots. */
data class StatutProposable(val id: String, val nom: String, val droits: Set<Droit>) {
    val resume: String get() = resumeDesDroits(droits)
}

/**
 * Ce qu'un statut permet, en quelques mots, sous son nom. Les statuts du
 * foyer sont libres : on lit leurs droits, jamais leur nom.
 */
fun resumeDesDroits(droits: Set<Droit>): String {
    if (droits.containsAll(Droit.entries)) return "Tous les droits"
    if (Droit.ADMINISTRER_LE_SERVEUR in droits || Droit.GERER_LES_STATUTS in droits) return "Administre le foyer"
    val gere = listOfNotNull(
        "les tâches".takeIf { Droit.GERER_LES_TACHES in droits },
        "les rendez-vous".takeIf { Droit.GERER_LES_RENDEZ_VOUS in droits },
    )
    val base = when {
        gere.isNotEmpty() -> "Gère " + gere.joinToString(" et ")
        Droit.FAIRE_LES_TACHES in droits -> "Fait les tâches"
        else -> "Consulte seulement"
    }
    return if (Droit.GERER_LES_MEMBRES in droits) "$base · invite" else base
}

/** « expire dans 6 jours », « expire dans 3 heures ». */
fun expireDans(expireLe: Instant, maintenant: Instant): String {
    val heures = ((expireLe - maintenant).inWholeMinutes + 59) / 60
    return when {
        heures <= 1 -> "expire dans moins d’une heure"
        heures < 24 -> "expire dans $heures heures"
        else -> ((heures + 12) / 24).let { "expire dans $it jour${if (it > 1) "s" else ""}" }
    }
}

/** « jusqu’au 13 décembre » : le jour, à l'heure du foyer. */
fun jusquAu(expireLe: Instant, zone: TimeZone): String {
    val jour = expireLe.toLocalDateTime(zone).date
    val numero = if (jour.dayOfMonth == 1) "1er" else jour.dayOfMonth.toString()
    return "jusqu’au $numero ${MOIS[jour.monthNumber - 1]}"
}
