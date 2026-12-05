package org.myhousehold.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CodeBarresTest {
    /** Relit un EAN-13 dessiné, chiffre par chiffre : le dessin dit bien le code. */
    private fun relireEan13(m: String): String {
        val l = listOf("0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011")
        val r = l.map { s -> s.map { if (it == '0') '1' else '0' }.joinToString("") }
        val g = r.map { it.reversed() }
        val parites = listOf("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")
        val gauche = (0 until 6).map { m.substring(3 + it * 7, 10 + it * 7) }
        val parite = gauche.joinToString("") { if (it in l) "L" else "G" }
        val premier = parites.indexOf(parite)
        val chiffresGauche = gauche.joinToString("") { s -> (if (s in l) l.indexOf(s) else g.indexOf(s)).toString() }
        val droite = (0 until 6).joinToString("") { r.indexOf(m.substring(50 + it * 7, 57 + it * 7)).toString() }
        return "$premier$chiffresGauche$droite"
    }

    @Test
    fun `un EAN-13 valide se dessine et se relit`() {
        val d = dessinerCode("3400930000007")!!
        assertEquals("EAN-13", d.format)
        assertEquals(95, d.modules.length)
        assertEquals("3400930000007", relireEan13(d.modules))
    }

    @Test
    fun `une clé fausse ne donne pas un EAN mais un Code 128`() {
        assertEquals("Code 128", dessinerCode("3400930000008")!!.format)
    }

    @Test
    fun `un UPC-A se dessine comme un EAN-13 précédé d'un zéro`() {
        val d = dessinerCode("036000291452")!!
        assertEquals("UPC-A", d.format)
        assertEquals("0036000291452", relireEan13(d.modules))
    }

    @Test
    fun `un EAN-8 fait 67 modules`() {
        val d = dessinerCode("96385074")!!
        assertEquals("EAN-8", d.format)
        assertEquals(67, d.modules.length)
    }

    @Test
    fun `le Code 128 du site donne les mêmes modules`() {
        // « LOT-A42 » : départ B (104), 7 caractères, contrôle, arrêt.
        val d = dessinerCode("LOT-A42")!!
        assertEquals("Code 128", d.format)
        assertEquals(11 * 9 + 13, d.modules.length)
        assertEquals("11010010000", d.modules.take(11))
        assertEquals("1100011101011", d.modules.takeLast(13))
    }

    @Test
    fun `hors ASCII ou trop long, rien ne se dessine`() {
        assertNull(dessinerCode("Café"))
        assertNull(dessinerCode("x".repeat(41)))
        assertNull(dessinerCode("  "))
    }

    @Test
    fun `les barres regroupent les modules sans mêler les gardes`() {
        val d = dessinerCode("3400930000007")!!
        assertEquals(d.modules.count { it == '1' }, d.barres.sumOf { it.largeur })
        assertEquals(true, d.barres.first().garde)
    }
}
