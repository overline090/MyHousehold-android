package org.myhousehold.core

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TacheLongueTest {
    private val jour = LocalDate(2026, 3, 10)
    private val bruxelles = TimeZone.of("Europe/Brussels")

    @Test
    fun `sans date limite, elle est simplement en cours`() {
        assertEquals(EtatTacheLongue(EtatLongue.EN_COURS, null), etatLongue(null, null, null, jour))
    }

    @Test
    fun `avant son jour de début, elle attend`() {
        assertEquals(EtatLongue.PAS_COMMENCEE, etatLongue(LocalDate(2026, 3, 11), null, null, jour).etat)
        assertEquals(EtatLongue.EN_COURS, etatLongue(jour, null, null, jour).etat)
    }

    @Test
    fun `orange sept jours avant la date limite, rouge après`() {
        assertEquals(EtatTacheLongue(EtatLongue.EN_COURS, 8), etatLongue(null, LocalDate(2026, 3, 18), null, jour))
        assertEquals(EtatLongue.BIENTOT, etatLongue(null, LocalDate(2026, 3, 17), null, jour).etat)
        assertEquals(EtatTacheLongue(EtatLongue.BIENTOT, 0), etatLongue(null, jour, null, jour))
        assertEquals(EtatTacheLongue(EtatLongue.EN_RETARD, -1), etatLongue(null, LocalDate(2026, 3, 9), null, jour))
    }

    @Test
    fun `terminée l'emporte sur tout`() {
        val etat = etatLongue(null, LocalDate(2026, 1, 1), Instant.parse("2026-02-01T10:00:00Z"), jour)
        assertEquals(EtatLongue.TERMINEE, etat.etat)
    }

    private fun saisie(id: String, quand: String, qui: String = "marie") =
        Occurrence(id = id, tacheId = "t", etat = EtatOccurrence.FAITE, faiteLe = Instant.parse(quand), faiteParId = qui)

    @Test
    fun `un jour travaillé compte une fois, au fuseau du foyer`() {
        val jours = joursTravailles(
            listOf(
                saisie("a", "2026-03-02T08:00:00Z"),
                saisie("b", "2026-03-01T09:00:00Z"),
                saisie("c", "2026-03-01T17:00:00Z", "paul"),
                // 23 h 30 UTC, c'est déjà le 3 à Bruxelles.
                saisie("d", "2026-03-02T23:30:00Z"),
            ),
            bruxelles,
        )
        assertEquals(listOf(LocalDate(2026, 3, 1), LocalDate(2026, 3, 2), LocalDate(2026, 3, 3)), jours)
    }

    @Test
    fun `fait aujourd'hui, c'est ma saisie du jour, pas celle d'un autre`() {
        val saisies = listOf(saisie("a", "2026-03-10T09:00:00Z", "paul"), saisie("b", "2026-03-09T09:00:00Z"))
        assertNull(saisieDuJour(saisies, "marie", jour, bruxelles))
        assertEquals("a", saisieDuJour(saisies, "paul", jour, bruxelles)?.id)
    }

    @Test
    fun `une tâche longue n'a ni répétition ni délai, et sa date limite suit son début`() {
        val base = Tache(id = "t", titre = "Terrasse", sorte = SorteDeTache.LONGUE)
        assertTrue(base.coherente)
        assertTrue(base.copy(debutSerie = jour, dateLimite = jour).coherente)
        assertFalse(base.copy(debutSerie = jour, dateLimite = LocalDate(2026, 3, 9)).coherente)
        assertFalse(base.copy(repetition = Repetition.ChaqueJour(1)).coherente)
        assertFalse(base.copy(modeAssignation = ModeAssignation.TOUR_DE_ROLE, participants = listOf("a", "b")).coherente)
    }
}
