package org.myhousehold.core

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RangerParGroupeTest {
    private val cuisine = GroupeDeTaches("c", "Cuisine", position = 1)
    private val jardin = GroupeDeTaches("j", "Jardin", position = 0)

    @Test
    fun `les groupes suivent l'ordre du foyer, sans groupe à la fin`() {
        val elements = listOf("vaisselle" to cuisine, "courrier" to null, "tondre" to jardin, "four" to cuisine)
        val sections = rangerParGroupe(elements) { it.second }
        assertEquals(listOf("j", "c", null), sections.map { it.groupe?.id })
        assertEquals(listOf("vaisselle", "four"), sections[1].elements.map { it.first })
        assertEquals(listOf("courrier"), sections[2].elements.map { it.first })
    }

    @Test
    fun `rien à ranger, aucune section`() {
        assertTrue(rangerParGroupe(emptyList<Pair<String, GroupeDeTaches?>>()) { it.second }.isEmpty())
    }

    @Test
    fun `une heure limite demande une date limite`() {
        val ponctuelle = Tache("t", "Rendre le dossier", sorte = SorteDeTache.PONCTUELLE, heure = LocalTime(18, 0))
        assertFalse(ponctuelle.coherente)
        assertTrue(ponctuelle.copy(dateLimite = LocalDate(2026, 12, 13)).coherente)
        val longue = ponctuelle.copy(sorte = SorteDeTache.LONGUE)
        assertFalse(longue.coherente)
        assertTrue(longue.copy(dateLimite = LocalDate(2026, 12, 13)).coherente)
    }
}
