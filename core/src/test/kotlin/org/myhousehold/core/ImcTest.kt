package org.myhousehold.core

import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Les mêmes chiffres que le serveur (src/sante/calculs.ts). */
class ImcTest {
    @Test
    fun `poids de forme`() {
        assertEquals(60.0, Sante.poidsMinimum(180))
        assertEquals(80.6, Sante.poidsMaximum(180))
        assertEquals(67.7, Sante.poidsMaximum(165))
    }

    @Test
    fun `poids idéal selon Lorentz, ramené dans la corpulence normale`() {
        assertEquals(72.5, Sante.poidsIdeal(180, Sexe.HOMME))
        assertEquals(68.0, Sante.poidsIdeal(180, Sexe.FEMME))
        assertEquals(59.0, Sante.poidsIdeal(165, Sexe.FEMME))
        assertNull(Sante.poidsIdeal(180, null))
        assertNull(Sante.poidsIdeal(130, Sexe.FEMME))
        assertEquals(42.5, Sante.poidsIdeal(140, Sexe.HOMME))
    }

    @Test
    fun `catégories et classes d'obésité`() {
        assertEquals(CategorieImc.MAIGREUR, CategorieImc.de(18.4))
        assertEquals(CategorieImc.NORMALE, CategorieImc.de(18.5))
        assertEquals(CategorieImc.SURPOIDS, CategorieImc.de(25.5))
        assertEquals(CategorieImc.OBESITE, CategorieImc.de(41.0))
        assertEquals("Surpoids", Sante.corpulenceEnClair(25.5))
        assertEquals("Obésité modérée", Sante.corpulenceEnClair(31.0))
        assertEquals("Obésité sévère", Sante.corpulenceEnClair(36.0))
        assertEquals("Obésité morbide", Sante.corpulenceEnClair(40.0))
        assertEquals("Maigreur marquée", Sante.corpulenceEnClair(15.9))
    }

    @Test
    fun `IMC seulement pour un adulte qui a déclaré sexe et taille`() {
        assertTrue(Sante.imcPermis(Sexe.FEMME, 165, mineur = false))
        assertFalse(Sante.imcPermis(null, 165, mineur = false))
        assertFalse(Sante.imcPermis(Sexe.FEMME, null, mineur = false))
        assertFalse(Sante.imcPermis(Sexe.FEMME, 165, mineur = true))
    }

    @Test
    fun `la taille au moment d'une pesée`() {
        val mesures = listOf(
            MesureTaille("a", Instant.parse("2026-01-01T00:00:00Z"), 150.0),
            MesureTaille("b", Instant.parse("2026-06-01T00:00:00Z"), 155.0),
        )
        assertEquals(150.0, Sante.tailleLe(Instant.parse("2026-03-01T00:00:00Z"), mesures, 160))
        assertEquals(155.0, Sante.tailleLe(Instant.parse("2026-07-01T00:00:00Z"), mesures, 160))
        assertEquals(160.0, Sante.tailleLe(Instant.parse("2025-07-01T00:00:00Z"), mesures, 160))
    }
}
