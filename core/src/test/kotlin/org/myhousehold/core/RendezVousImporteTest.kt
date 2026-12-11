package org.myhousehold.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RendezVousImporteTest {
    @Test
    fun `une répétition simple se dit en clair`() {
        assertEquals("Chaque semaine (lundi, jeudi)", RendezVousImporte.repetitionEnClair("FREQ=WEEKLY;BYDAY=MO,TH"))
        assertEquals("Tous les 2 mois, 5 fois", RendezVousImporte.repetitionEnClair("FREQ=MONTHLY;INTERVAL=2;COUNT=5"))
        assertEquals("Chaque jour, jusqu’au 1er mars 2027", RendezVousImporte.repetitionEnClair("RRULE:FREQ=DAILY;UNTIL=20270301T000000Z"))
        assertEquals("Se répète", RendezVousImporte.repetitionEnClair("FREQ=SECONDLY"))
    }

    @Test
    fun `une durée`() {
        assertEquals("1 h 30", RendezVousImporte.dureeEnClair(90))
        assertEquals("45 min", RendezVousImporte.dureeEnClair(45))
        assertEquals("2 h", RendezVousImporte.dureeEnClair(120))
        assertNull(RendezVousImporte.dureeEnClair(0))
    }

    @Test
    fun `la description perd ses balises et garde ses liens`() {
        val texte = RendezVousImporte.texteSeul("Salle B<br>Visio : <a href=\"https://x.test/r\">https://x.test/r</a>. <script>alert(1)</script>Merci &amp; à bientôt")
        assertEquals("Salle B\nVisio : https://x.test/r. alert(1)Merci & à bientôt", texte)
        val morceaux = RendezVousImporte.morceaux(texte)
        assertEquals(RendezVousImporte.Morceau("https://x.test/r", true), morceaux[1])
        assertEquals(". alert(1)Merci & à bientôt", morceaux[2].texte)
    }
}
