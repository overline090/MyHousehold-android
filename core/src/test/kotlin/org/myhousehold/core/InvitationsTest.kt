package org.myhousehold.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

class InvitationsTest {
    private val empreinte = "4ae631cdc79e4ebd3ab8ef1d" + "0".repeat(40)

    @Test
    fun `le QR code d'une invitation se relit`() {
        val texte = lienDInvitation(AdresseServeur("https://192.168.1.20:3443"), empreinte.uppercase(), "k7qm-2xpa")
        val lien = lienServeurDepuisQr(texte)
        assertEquals("https://192.168.1.20:3443", lien?.adresse?.url)
        assertEquals(empreinte, lien?.empreinte)
        assertEquals("K7QM2XPA", lien?.invitation)
        assertNull(lien?.code)
    }

    @Test
    fun `une invitation illisible est ignorée, pas le serveur`() {
        val lien = lienServeurDepuisQr(
            "myhousehold://serveur?adresse=https%3A%2F%2Fpi.local%3A3443&empreinte=$empreinte&invitation=%3Cscript%3E",
        )
        assertEquals("https://pi.local:3443", lien?.adresse?.url)
        assertNull(lien?.invitation)
    }

    @Test
    fun `le code se lit en deux groupes`() {
        assertEquals("K7QM-2XPA", codeDInvitationLisible("k7qm2xpa"))
        assertEquals("K7QM-2XPA", codeDInvitationLisible(" K7QM-2XPA "))
    }

    @Test
    fun `les droits des statuts par défaut se résument`() {
        assertEquals("Tous les droits", resumeDesDroits(Droit.entries.toSet()))
        assertEquals(
            "Gère les tâches et les rendez-vous",
            resumeDesDroits(setOf(Droit.VOIR, Droit.FAIRE_LES_TACHES, Droit.GERER_LES_TACHES, Droit.GERER_LES_RENDEZ_VOUS)),
        )
        assertEquals("Fait les tâches", resumeDesDroits(setOf(Droit.VOIR, Droit.FAIRE_LES_TACHES)))
        assertEquals("Consulte seulement", resumeDesDroits(setOf(Droit.VOIR)))
        assertEquals("Gère les tâches · invite", resumeDesDroits(setOf(Droit.VOIR, Droit.GERER_LES_TACHES, Droit.GERER_LES_MEMBRES)))
        assertEquals("Administre le foyer", resumeDesDroits(setOf(Droit.VOIR, Droit.ADMINISTRER_LE_SERVEUR)))
    }

    @Test
    fun `l'expiration se dit simplement`() {
        val t = Instant.parse("2026-12-06T10:00:00Z")
        assertEquals("expire dans 7 jours", expireDans(t + 168.hours, t))
        assertEquals("expire dans 6 jours", expireDans(t + 150.hours, t))
        assertEquals("expire dans 5 heures", expireDans(t + 5.hours, t))
        assertEquals("expire dans moins d’une heure", expireDans(t + 0.5.hours, t))
        assertEquals("jusqu’au 13 décembre", jusquAu(t + 168.hours, TimeZone.of("Europe/Paris")))
        assertEquals("jusqu’au 1er janvier", jusquAu(Instant.parse("2027-01-01T12:00:00Z"), TimeZone.of("Europe/Paris")))
    }
}
