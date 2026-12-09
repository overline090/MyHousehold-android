package org.myhousehold.core

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Les mêmes cas que src/sante/calculs.spec.ts côté serveur. */
class SanteTest {
    @Test
    fun `le repere choisi, et un demi-litre de plus un jour de sport`() {
        val r = ReglagesSante(repere = Repere.HOMME)
        assertEquals(2000, Sante.objectifDuJour(r, 40, false))
        assertEquals(2500, Sante.objectifDuJour(r, 40, true))
        assertEquals(2000, Sante.objectifDuJour(r.copy(bonusSport = false), 40, true))
        assertEquals(2100, Sante.objectifDuJour(ReglagesSante(repere = Repere.FEMME), 40, true))
        assertEquals(1800, Sante.objectifDuJour(ReglagesSante(repere = Repere.PERSO, objectifMl = 1800, bonusSport = false), 40, false))
    }

    @Test
    fun `sans choix, selon l'age pour un enfant et le repere le plus bas pour un adulte`() {
        assertEquals(Repere.AGE, Sante.repereEffectif(null, 12))
        assertEquals(Repere.FEMME, Sante.repereEffectif(null, 30))
        assertEquals(Repere.FEMME, Sante.repereEffectif(null, null))
        assertEquals(1100, Sante.objectifDuJour(ReglagesSante(bonusSport = false), 6, false))
        assertEquals(1400, Sante.objectifDuJour(ReglagesSante(repere = Repere.AGE, bonusSport = false), 12, false))
        assertEquals(900, Sante.objectifDuJour(ReglagesSante(repere = Repere.AGE, bonusSport = false), 2, false))
    }

    @Test
    fun `l'age en annees pleines`() {
        assertEquals(11, Sante.ageLe(LocalDate(2014, 6, 10), LocalDate(2026, 6, 9)))
        assertEquals(12, Sante.ageLe(LocalDate(2014, 6, 10), LocalDate(2026, 6, 10)))
        assertNull(Sante.ageLe(null, LocalDate(2026, 6, 10)))
    }

    @Test
    fun `l'objectif reparti sur la journee`() {
        assertEquals(969, Sante.attenduA(2100, 14 * 60, 480, 1260))
        assertEquals(0, Sante.attenduA(2100, 7 * 60, 480, 1260))
        assertEquals(2100, Sante.attenduA(2100, 22 * 60, 480, 1260))
        assertTrue(Sante.enRetard(700, 2100, 14 * 60, 480, 1260))
        assertFalse(Sante.enRetard(1000, 2100, 14 * 60, 480, 1260))
    }

    @Test
    fun `un rappel seulement en retard, dans la journee, et pas trop souvent`() {
        fun p(bu: Int, maintenant: Int, dernier: Int? = null) = Sante.prochainRappelEau(bu, 2100, maintenant, 480, 1260, 90, dernier)
        assertEquals(840, p(700, 840))
        assertEquals(480 + kotlin.math.ceil(780.0 * 1250 / 2100).toInt(), p(1000, 840))
        assertEquals(900, p(700, 840, 810))
        assertNull(p(2100, 840))
        assertNull(p(700, 1270))
    }

    @Test
    fun `l'imc, sa categorie et le poids vise le plus bas`() {
        assertEquals(24.26, Sante.imc(78.6, 180), 0.01)
        assertEquals(Corpulence.NORMALE, Sante.corpulence(24.3))
        assertEquals(Corpulence.INSUFFISANCE, Sante.corpulence(18.4))
        assertEquals(Corpulence.SURPOIDS, Sante.corpulence(25.0))
        assertEquals(Corpulence.OBESITE, Sante.corpulence(30.0))
        assertEquals(60.0, Sante.poidsMinimum(180))
        assertEquals(50.4, Sante.poidsMinimum(165))
    }

    @Test
    fun `la duree selon le rythme`() {
        assertEquals(15, Sante.semainesPourAtteindre(78.6, 75.0, Rythme.DOUX))
        assertEquals(8, Sante.semainesPourAtteindre(78.6, 75.0, Rythme.REGULIER))
        assertNull(Sante.semainesPourAtteindre(78.6, 75.0, Rythme.SANS_DATE))
        assertEquals(4, Sante.semainesPourAtteindre(76.0, 75.0, Rythme.DOUX))
    }

    @Test
    fun `la moyenne de la semaine et la courbe lissee`() {
        val m = Instant.parse("2026-12-09T08:00:00Z")
        val p = listOf(
            Pesee("a", Instant.parse("2026-11-30T07:00:00Z"), 80.0),
            Pesee("b", Instant.parse("2026-12-03T07:00:00Z"), 79.0),
            Pesee("c", Instant.parse("2026-12-06T07:00:00Z"), 78.8),
            Pesee("d", Instant.parse("2026-12-09T07:00:00Z"), 78.4),
        )
        assertEquals(78.73, Sante.moyenneDeLaSemaine(p, m)!!, 0.01)
        assertNull(Sante.moyenneDeLaSemaine(emptyList(), m))
        assertEquals(listOf(80.0, 79.5, 79.27, 79.05), Sante.moyenneGlissante(p).map { Math.round(it * 100) / 100.0 })
    }

    @Test
    fun `la prochaine fois qu'un rappel de sport sonne`() {
        // Mercredi 9 décembre 2026, 14 h.
        val mercredi = LocalDateTime(2026, 12, 9, 14, 0)
        val course = RappelSport("c", "Course à pied", 1 or 4 or 16, List(7) { "18:30" })
        assertEquals(LocalDateTime(2026, 12, 9, 18, 30), Sante.prochaineOccurrence(course, mercredi))
        assertEquals("Aujourd’hui à 18:30", Sante.prochaineFoisEnClair(course, mercredi))
        // Après 18 h 30 : vendredi.
        assertEquals("Vendredi à 18:30", Sante.prochaineFoisEnClair(course, LocalDateTime(2026, 12, 9, 19, 0)))
        // « Pas aujourd'hui » : le prochain est vendredi.
        assertEquals("Vendredi à 18:30", Sante.prochaineFoisEnClair(course, mercredi, LocalDate(2026, 12, 9)))
        val etirements = RappelSport("e", "Étirements", 127, listOf("7:15", "7:15", "7:15", "7:15", "7:15", "9:00", "9:00"), memeHeure = false)
        assertEquals("Demain à 7:15", Sante.prochaineFoisEnClair(etirements, mercredi))
        assertEquals("7:15 · 9:00 le week-end", Sante.heuresEnClair(etirements))
        assertEquals("En pause", Sante.prochaineFoisEnClair(course.copy(actif = false), mercredi))
        assertTrue(Sante.jourDeSport(listOf(course), 0))
        assertFalse(Sante.jourDeSport(listOf(course), 1))
        assertFalse(Sante.jourDeSport(listOf(course.copy(actif = false)), 0))
    }

    @Test
    fun `en clair`() {
        assertEquals("2,1 L", Sante.litres(2100))
        assertEquals("0,25 L", Sante.litres(250))
        assertEquals("0,7 L", Sante.litres(700))
        assertEquals("2,0 L", Sante.litres(2000))
        assertEquals("25 cl", Sante.cl(250))
        assertEquals("78,4 kg", Sante.kg(78.4))
        assertEquals("8 h", Sante.heureDeMinutes(480))
        assertEquals("1 h 30", Sante.heureDeMinutes(90))
        assertTrue(Sante.heureValide("7:15"))
        assertFalse(Sante.heureValide("25:00"))
    }
}
