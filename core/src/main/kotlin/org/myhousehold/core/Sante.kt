package org.myhousehold.core

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Le plugin Santé : boire, poids, rappels de sport.
 *
 * Les mêmes calculs que le serveur (src/sante/calculs.ts) et l'interface
 * web (web/src/lib/sante-calculs.ts) : les trois doivent rester identiques.
 *
 * Repères de l'EFSA pour l'eau : 2,0 L par jour pour une femme, 2,5 L pour
 * un homme, tout compris. Les repas en apportent environ un cinquième :
 * restent 1,6 L et 2,0 L à boire.
 */
enum class Repere { HOMME, FEMME, AGE, PERSO }

/** Déclaré dans Mon compte, facultatif : requis pour l'IMC, le poids de forme et le suivi de taille. */
enum class Sexe(val libelle: String) { FEMME("Femme"), HOMME("Homme") }

enum class Rythme(val kgParSemaine: Double?) { DOUX(0.25), REGULIER(0.5), SANS_DATE(null) }

enum class Corpulence(val libelle: String) {
    INSUFFISANCE("Insuffisance pondérale"),
    NORMALE("Corpulence normale"),
    SURPOIDS("Surpoids"),
    OBESITE("Obésité"),
}

/**
 * Les quatre catégories de l'IMC d'un adulte (OMS), avec leurs bornes :
 * de quoi les nommer et les colorer sur une réglette ou une courbe.
 */
enum class CategorieImc(val libelle: String, val de: Double, val a: Double) {
    MAIGREUR("Maigreur", 0.0, 18.5),
    NORMALE("Normal", 18.5, 25.0),
    SURPOIDS("Surpoids", 25.0, 30.0),
    OBESITE("Obésité", 30.0, 100.0),
    ;

    companion object {
        fun de(imc: Double): CategorieImc = entries.firstOrNull { imc < it.a } ?: OBESITE
    }
}

/** Une mesure de taille datée : le suivi de taille. */
data class MesureTaille(val id: String, val quand: Instant, val cm: Double)

/** Mes réglages. Rien n'est partagé par défaut ; le repère choisi ne sort pas du téléphone ni du serveur. */
data class ReglagesSante(
    val repere: Repere? = null,
    val objectifMl: Int? = null,
    val bonusSport: Boolean = true,
    val rappelsEau: Boolean = false,
    val debut: Int = 480,
    val fin: Int = 1260,
    val ecart: Int = 90,
    val tailleCm: Int? = null,
    val poidsVise: Double? = null,
    val rythme: Rythme = Rythme.DOUX,
    val sportif: Boolean = false,
    val partageBoire: Boolean = false,
    val partagePoids: Boolean = false,
    val partageSport: Boolean = false,
    /** Propre à ce téléphone : l'échange avec Health Connect. */
    val healthConnect: Boolean = false,
    /** Du compte (Mon profil), recopiés ici : l'IMC en a besoin. */
    val sexe: Sexe? = null,
    /** Suivre sa taille : un onglet Taille, des mesures, une courbe. */
    val suiviTaille: Boolean = false,
    /** Calculés par le serveur depuis la date de naissance ; null sans elle. */
    val age: Int? = null,
    val mineur: Boolean = false,
)

data class Boisson(val id: String, val quand: Instant, val ml: Int)

data class Pesee(
    val id: String,
    val quand: Instant,
    val kg: Double,
    val tourDeTaille: Double? = null,
    /** MANUEL, ou HEALTH_CONNECT (une balance, une autre app). */
    val source: String = "MANUEL",
)

/**
 * Un rappel de sport : un nom, des jours (lundi = bit 0), sept heures
 * « H:MM » du lundi au dimanche — identiques si « la même chaque jour ».
 */
data class RappelSport(
    val id: String,
    val nom: String,
    val jours: Int,
    val heures: List<String>,
    val memeHeure: Boolean = true,
    val actif: Boolean = true,
    val position: Int = 0,
) {
    fun prevu(jour: Int): Boolean = Sante.prevuCeJour(jours, jour)
    fun heure(jour: Int): String = heures.getOrElse(jour) { heures.firstOrNull() ?: "18:30" }
}

object Sante {
    const val REPERE_HOMME_ML = 2000
    const val REPERE_FEMME_ML = 1600
    const val BONUS_SPORT_ML = 500
    const val VERRE_ML = 250
    const val MAJORITE = 18
    const val IMC_MINIMUM = 18.5
    const val IMC_MAXIMUM = 24.9
    val LETTRES = listOf("L", "M", "M", "J", "V", "S", "D")
    val JOURS = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
    private val HEURE = Regex("^([01]?\\d|2[0-3]):[0-5]\\d$")

    // ── Boire ──────────────────────────────────────────────────────

    /** Ce qu'il reste à boire selon l'âge, boissons seulement. */
    fun objectifSelonAge(age: Int?): Int = when {
        age == null || age >= 14 -> 1600
        age >= 9 -> 1400
        age >= 4 -> 1100
        else -> 900
    }

    fun ageLe(naissance: LocalDate?, jour: LocalDate): Int? {
        naissance ?: return null
        val avant = jour.monthNumber < naissance.monthNumber ||
            (jour.monthNumber == naissance.monthNumber && jour.dayOfMonth < naissance.dayOfMonth)
        return jour.year - naissance.year - if (avant) 1 else 0
    }

    fun estMineur(age: Int?): Boolean = age != null && age < MAJORITE

    /** Sans choix : selon l'âge pour un enfant, le repère le plus bas pour un adulte. */
    fun repereEffectif(repere: Repere?, age: Int?): Repere = repere ?: if (estMineur(age)) Repere.AGE else Repere.FEMME

    fun objectifDuJour(r: ReglagesSante, age: Int?, jourDeSport: Boolean): Int {
        val base = when (repereEffectif(r.repere, age)) {
            Repere.HOMME -> REPERE_HOMME_ML
            Repere.FEMME -> REPERE_FEMME_ML
            Repere.AGE -> objectifSelonAge(age)
            Repere.PERSO -> r.objectifMl ?: REPERE_FEMME_ML
        }
        return base + if (r.bonusSport && jourDeSport) BONUS_SPORT_ML else 0
    }

    /** Un jour de sport : un rappel actif prévu ce jour-là (lundi = 0). */
    fun jourDeSport(rappels: List<RappelSport>, jour: Int): Boolean = rappels.any { it.actif && it.prevu(jour) }

    /** Ce qu'on prévoyait d'avoir bu à cette minute : l'objectif réparti sur la journée. */
    fun attenduA(objectif: Int, minute: Int, debut: Int, fin: Int): Int = when {
        fin <= debut || minute <= debut -> 0
        minute >= fin -> objectif
        else -> (objectif.toDouble() * (minute - debut) / (fin - debut)).roundToInt()
    }

    fun enRetard(bu: Int, objectif: Int, minute: Int, debut: Int, fin: Int): Boolean =
        bu < objectif && bu < attenduA(objectif, minute, debut, fin)

    /**
     * La prochaine minute où rappeler de boire, ou null : quand le rythme
     * dépasse ce qui a été bu d'un verre, jamais avant `dernier + ecart`,
     * jamais hors de la journée, jamais une fois l'objectif atteint.
     */
    fun prochainRappelEau(bu: Int, objectif: Int, maintenant: Int, debut: Int, fin: Int, ecart: Int, dernier: Int?): Int? {
        if (bu >= objectif || fin <= debut) return null
        val cible = minOf(bu + VERRE_ML, objectif)
        var minute = debut + ceil((fin - debut).toDouble() * cible / objectif).toInt()
        minute = maxOf(minute, maintenant, debut)
        if (dernier != null) minute = maxOf(minute, dernier + ecart)
        return minute.takeIf { it < fin }
    }

    // ── Poids ──────────────────────────────────────────────────────

    fun imc(kg: Double, tailleCm: Int): Double {
        val m = tailleCm / 100.0
        return kg / (m * m)
    }

    /** Les seuils de l'OMS, pour un adulte. */
    fun corpulence(imc: Double): Corpulence = when {
        imc < 18.5 -> Corpulence.INSUFFISANCE
        imc < 25 -> Corpulence.NORMALE
        imc < 30 -> Corpulence.SURPOIDS
        else -> Corpulence.OBESITE
    }

    /** Le nom en entier, avec la classe d'obésité : modérée, sévère, morbide. */
    fun corpulenceEnClair(imc: Double): String = when {
        imc < 16 -> "Maigreur marquée"
        imc < 18.5 -> "Maigreur"
        imc < 25 -> "Corpulence normale"
        imc < 30 -> "Surpoids"
        imc < 35 -> "Obésité modérée"
        imc < 40 -> "Obésité sévère"
        else -> "Obésité morbide"
    }

    /** L'IMC et le poids de forme : un adulte qui a déclaré son sexe et sa taille. */
    fun imcPermis(sexe: Sexe?, tailleCm: Int?, mineur: Boolean): Boolean = !mineur && sexe != null && tailleCm != null

    /** Le poids le plus haut d'une corpulence normale : celui d'un IMC de 24,9. */
    fun poidsMaximum(tailleCm: Int): Double {
        val m = tailleCm / 100.0
        return floor(IMC_MAXIMUM * m * m * 10) / 10
    }

    /**
     * Un poids « idéal » indicatif, selon la formule de Lorentz : taille − 100
     * − (taille − 150) / 4 pour un homme, / 2,5 pour une femme. Ramené dans la
     * corpulence normale, et seulement de 140 à 220 cm.
     */
    fun poidsIdeal(tailleCm: Int, sexe: Sexe?): Double? {
        if (sexe == null || tailleCm < 140 || tailleCm > 220) return null
        val brut = tailleCm - 100 - (tailleCm - 150) / (if (sexe == Sexe.HOMME) 4.0 else 2.5)
        val borne = brut.coerceIn(poidsMinimum(tailleCm), poidsMaximum(tailleCm))
        return Math.round(borne * 10) / 10.0
    }

    /** La taille au moment d'une pesée : la dernière mesure d'avant, sinon celle du compte. */
    fun tailleLe(quand: Instant, mesures: List<MesureTaille>, parDefaut: Int?): Double? =
        mesures.filter { it.quand <= quand }.maxByOrNull { it.quand }?.cm ?: parDefaut?.toDouble()

    /** Le poids visé le plus bas qu'on propose : celui d'un IMC de 18,5. */
    fun poidsMinimum(tailleCm: Int): Double {
        val m = tailleCm / 100.0
        return ceil(IMC_MINIMUM * m * m * 10) / 10
    }

    fun semainesPourAtteindre(actuel: Double, vise: Double, rythme: Rythme): Int? {
        val pas = rythme.kgParSemaine ?: return null
        // Le millionième retranché évite qu'une erreur d'arrondi ajoute une semaine.
        return ceil(abs(actuel - vise) / pas - 1e-6).toInt()
    }

    /** La moyenne des pesées des sept derniers jours, ou null. */
    fun moyenneDeLaSemaine(pesees: List<Pesee>, maintenant: Instant): Double? {
        val depuis = maintenant.toEpochMilliseconds() - 7 * 86_400_000L
        val l = pesees.filter { it.quand.toEpochMilliseconds() in (depuis + 1)..maintenant.toEpochMilliseconds() }
        return if (l.isEmpty()) null else l.sumOf { it.kg } / l.size
    }

    /** La courbe lissée : chaque point est la moyenne des quatre dernières pesées. */
    fun moyenneGlissante(pesees: List<Pesee>, n: Int = 4): List<Double> {
        val tri = pesees.sortedBy { it.quand }
        return tri.indices.map { i -> tri.subList(maxOf(0, i - n + 1), i + 1).let { f -> f.sumOf { it.kg } / f.size } }
    }

    // ── Rappels de sport ───────────────────────────────────────────

    fun prevuCeJour(jours: Int, jour: Int): Boolean = jours and (1 shl jour) != 0

    fun heureValide(h: String): Boolean = HEURE.matches(h)

    fun minutesDe(h: String): Int = h.split(':').let { (it[0].toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }

    /** Les heures d'un rappel, lisibles : « 18:30 », « 7:15 · 9:00 le week-end ». */
    fun heuresEnClair(r: RappelSport): String {
        val jours = (0..6).filter { r.prevu(it) }
        val heures = jours.map { r.heure(it) }
        if (r.memeHeure || heures.toSet().size <= 1) return heures.firstOrNull() ?: r.heure(0)
        val semaine = jours.filter { it < 5 }.map { r.heure(it) }.toSet()
        val weekend = jours.filter { it >= 5 }.map { r.heure(it) }.toSet()
        if (semaine.size == 1 && weekend.size == 1) return "${semaine.first()} · ${weekend.first()} le week-end"
        return jours.joinToString(" · ") { "${LETTRES[it]} ${r.heure(it)}" }
    }

    /**
     * La prochaine fois qu'un rappel sonne après `maintenant` (heure
     * locale), ou null s'il est en pause. `sauter` : un jour où il ne
     * sonne plus (« Pas aujourd'hui »).
     */
    fun prochaineOccurrence(r: RappelSport, maintenant: LocalDateTime, sauter: LocalDate? = null): LocalDateTime? {
        if (!r.actif || r.jours and 0x7F == 0) return null
        for (d in 0..7) {
            val date = maintenant.date.plus(DatePeriod(days = d))
            val jour = date.dayOfWeek.ordinal
            if (!r.prevu(jour) || date == sauter) continue
            val m = minutesDe(r.heure(jour))
            val quand = date.atTime(LocalTime(m / 60, m % 60))
            if (quand > maintenant) return quand
        }
        return null
    }

    /** « Aujourd’hui à 18:30 », « Demain à 7:15 », « Lundi à 18:30 », « En pause ». */
    fun prochaineFoisEnClair(r: RappelSport, maintenant: LocalDateTime, sauter: LocalDate? = null): String {
        val q = prochaineOccurrence(r, maintenant, sauter) ?: return "En pause"
        val ecart = q.date.toEpochDays() - maintenant.date.toEpochDays()
        val jour = when (ecart) {
            0 -> "Aujourd’hui"
            1 -> "Demain"
            else -> JOURS[q.date.dayOfWeek.ordinal].replaceFirstChar { it.uppercase() }
        }
        return "$jour à ${q.hour}:${q.minute.toString().padStart(2, '0')}"
    }

    // ── En clair ───────────────────────────────────────────────────

    /** « 2,1 L », « 0,25 L ». */
    fun litres(ml: Int): String {
        val centilitres = (ml / 10.0).roundToInt()
        val entier = centilitres / 100
        val reste = centilitres % 100
        val decimales = when {
            reste == 0 -> "0"
            reste % 10 == 0 -> "${reste / 10}"
            else -> reste.toString().padStart(2, '0')
        }
        return "$entier,$decimales L"
    }

    /** « 25 cl ». */
    fun cl(ml: Int): String = if (ml % 10 == 0) "${ml / 10} cl" else "${ml / 10},${ml % 10} cl"

    /** « 78,4 kg ». */
    fun kg(v: Double, decimales: Int = 1): String =
        if (decimales == 0) "${v.roundToInt()} kg" else String.format(java.util.Locale.FRANCE, "%.${decimales}f kg", v)

    /** Minutes depuis minuit → « 8 h », « 21 h 30 ». */
    fun heureDeMinutes(m: Int): String = if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${(m % 60).toString().padStart(2, '0')}"
}
