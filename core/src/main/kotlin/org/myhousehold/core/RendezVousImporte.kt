package org.myhousehold.core

/**
 * Un rendez-vous venu d'un agenda externe, dit en clair : sa répétition,
 * sa durée, sa description. Il se lit, il ne se modifie pas ici.
 */
object RendezVousImporte {
    private val JOURS = mapOf(
        "MO" to "lundi", "TU" to "mardi", "WE" to "mercredi", "TH" to "jeudi",
        "FR" to "vendredi", "SA" to "samedi", "SU" to "dimanche",
    )
    private val MOIS = listOf(
        "janvier", "février", "mars", "avril", "mai", "juin",
        "juillet", "août", "septembre", "octobre", "novembre", "décembre",
    )

    /** La règle iCalendar, dite simplement : « Chaque semaine (lundi, jeudi), jusqu'au 3 mars 2027 ». */
    fun repetitionEnClair(rrule: String): String {
        val p = rrule.removePrefix("RRULE:").split(';').mapNotNull { morceau ->
            morceau.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0].uppercase() to it[1] }
        }.toMap()
        val n = p["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val base = when (p["FREQ"]) {
            "DAILY" -> if (n > 1) "Tous les $n jours" else "Chaque jour"
            "WEEKLY" -> if (n > 1) "Toutes les $n semaines" else "Chaque semaine"
            "MONTHLY" -> if (n > 1) "Tous les $n mois" else "Chaque mois"
            "YEARLY" -> if (n > 1) "Tous les $n ans" else "Chaque année"
            else -> "Se répète"
        }
        val le = p["BYDAY"]?.split(',')?.joinToString(", ") { JOURS[it.takeLast(2)] ?: it }?.let { " ($it)" }.orEmpty()
        val jusque = p["UNTIL"]?.takeIf { it.length >= 8 }?.let { u ->
            val annee = u.substring(0, 4)
            val mois = u.substring(4, 6).toIntOrNull()?.let { MOIS.getOrNull(it - 1) }
            val jour = u.substring(6, 8).toIntOrNull()
            if (mois == null || jour == null) null else ", jusqu’au ${if (jour == 1) "1er" else jour} $mois $annee"
        } ?: p["COUNT"]?.toIntOrNull()?.let { ", $it fois" }.orEmpty()
        return base + le + jusque
    }

    /** « 1 h 30 », « 45 min » ; null pour une durée nulle. */
    fun dureeEnClair(minutes: Long): String? {
        if (minutes <= 0) return null
        val h = minutes / 60
        val m = minutes % 60
        return if (h == 0L) "$m min" else if (m == 0L) "$h h" else "$h h ${m.toString().padStart(2, '0')}"
    }

    /**
     * La description telle que l'agenda l'a écrite, parfois avec un peu de
     * HTML (Google) : on n'en garde que le texte, jamais les balises.
     */
    fun texteSeul(description: String): String = description
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</(p|div|li)>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&amp;", "&")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    /** Un morceau de texte, ou un lien http(s) à rendre cliquable. */
    data class Morceau(val texte: String, val lien: Boolean)

    private val LIEN = Regex("https?://[^\\s<>\"]+")

    /** Le texte découpé autour de ses liens ; la ponctuation qui finit une phrase reste du texte. */
    fun morceaux(texte: String): List<Morceau> {
        val resultat = mutableListOf<Morceau>()
        var depuis = 0
        for (m in LIEN.findAll(texte)) {
            val lien = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')')
            if (m.range.first > depuis) resultat += Morceau(texte.substring(depuis, m.range.first), false)
            resultat += Morceau(lien, true)
            depuis = m.range.first + lien.length
        }
        if (depuis < texte.length) resultat += Morceau(texte.substring(depuis), false)
        return resultat
    }
}
