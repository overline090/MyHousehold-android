package org.myhousehold.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

class AgendaDuTelephoneTest {
    private val t0 = Instant.parse("2026-12-10T15:30:00Z")
    private val t1 = Instant.parse("2026-12-10T16:15:00Z")

    private fun rv(id: String, titre: String = "Dentiste — Lou", importe: Boolean = false, origine: String? = null) =
        RendezVous(id = id, titre = titre, debut = t0, fin = t1, importe = importe, origine = origine)

    private fun ligne(
        idTel: Long,
        rv: RendezVous?,
        titre: String = rv?.titre ?: "Kiné",
        modifie: Boolean = false,
        supprime: Boolean = false,
        repete: Boolean = false,
        prive: Boolean = false,
    ) = EvenementDuTelephone(
        idTelephone = idTel,
        idFoyer = rv?.id,
        titre = titre,
        lieu = rv?.lieu,
        debut = rv?.debut ?: t0,
        fin = rv?.fin ?: t1,
        modifie = modifie,
        supprime = supprime,
        repete = repete,
        prive = prive,
    )

    private fun rapprocher(
        foyer: List<RendezVous>,
        telephone: List<EvenementDuTelephone>,
        deja: Set<String> = telephone.mapNotNull { it.idFoyer }.toSet(),
        peutModifier: Boolean = true,
        visibilite: Visibilite = Visibilite.FOYER,
        suppressions: Suppressions = Suppressions.NORMALES,
    ) = rapprocher(foyer, telephone, deja, peutModifier, "marie", visibilite, suppressions) { "nouveau" }

    @Test
    fun `la première fois, tout le foyer est copié sur le téléphone`() {
        val r = rapprocher(listOf(rv("a"), rv("b")), emptyList())
        assertEquals(listOf(GesteAgenda.Ecrire(rv("a"), null), GesteAgenda.Ecrire(rv("b"), null)), r.gestes)
        assertEquals(setOf("a", "b"), r.surLeTelephone)
        assertEquals("2 rendez-vous du foyer mis à jour sur le téléphone", r.notes.single().texte)
    }

    @Test
    fun `rien ne bouge quand les deux côtés sont pareils`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"))))
        assertTrue(r.gestes.isEmpty())
        assertTrue(r.notes.isEmpty())
        assertEquals(setOf("a"), r.surLeTelephone)
    }

    @Test
    fun `un changement du foyer est recopié sur le téléphone`() {
        val r = rapprocher(listOf(rv("a", titre = "Dentiste — Léa")), listOf(ligne(1, rv("a"))))
        assertEquals(listOf(GesteAgenda.Ecrire(rv("a", titre = "Dentiste — Léa"), 1)), r.gestes)
    }

    @Test
    fun `un rendez-vous retiré du foyer est retiré du téléphone`() {
        val r = rapprocher(emptyList(), listOf(ligne(1, rv("a"))))
        assertEquals(listOf(GesteAgenda.Effacer(1)), r.gestes)
        assertTrue(r.surLeTelephone.isEmpty())
    }

    @Test
    fun `un rendez-vous ajouté sur le téléphone devient un rendez-vous du foyer`() {
        val r = rapprocher(emptyList(), listOf(ligne(7, null, titre = "Kiné — Paul", modifie = true)))
        val creer = r.gestes.single() as GesteAgenda.Creer
        assertEquals("nouveau", creer.rendezVous.id)
        assertEquals("Kiné — Paul", creer.rendezVous.titre)
        assertEquals(listOf("marie"), creer.rendezVous.participants)
        assertEquals(Visibilite.FOYER, creer.rendezVous.visibilite)
        assertEquals(7, creer.idTelephone)
        assertEquals("« Kiné — Paul » ajouté depuis le téléphone", r.notes.single().texte)
    }

    @Test
    fun `privé sur le téléphone, ou par défaut, il est privé au foyer`() {
        val prive = rapprocher(emptyList(), listOf(ligne(7, null, modifie = true, prive = true)))
        assertEquals(Visibilite.PRIVE, (prive.gestes.single() as GesteAgenda.Creer).rendezVous.visibilite)
        val parDefaut = rapprocher(emptyList(), listOf(ligne(7, null, modifie = true)), visibilite = Visibilite.PRIVE)
        assertEquals(Visibilite.PRIVE, (parDefaut.gestes.single() as GesteAgenda.Creer).rendezVous.visibilite)
    }

    @Test
    fun `un rendez-vous répété créé sur le téléphone y reste`() {
        val r = rapprocher(emptyList(), listOf(ligne(7, null, titre = "Piscine", modifie = true, repete = true)))
        assertEquals(listOf(GesteAgenda.Garder(7)), r.gestes)
        assertEquals(SorteDeNote.REPETE, r.notes.single().sorte)
        // Une fois pris acte, il ne revient plus.
        assertTrue(rapprocher(emptyList(), listOf(ligne(7, null, repete = true))).gestes.isEmpty())
    }

    @Test
    fun `un changement fait sur le téléphone part au foyer`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"), titre = "Dentiste — Lou et Léa", modifie = true)))
        assertEquals(listOf(GesteAgenda.Modifier(rv("a", titre = "Dentiste — Lou et Léa"), 1)), r.gestes)
        assertEquals(SorteDeNote.ENVOYE, r.notes.single().sorte)
    }

    @Test
    fun `une ligne marquée changée mais identique est seulement prise en compte`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"), modifie = true)))
        assertEquals(listOf(GesteAgenda.Garder(1)), r.gestes)
        assertTrue(r.notes.isEmpty())
    }

    @Test
    fun `une fois d'une série changée sur le téléphone y est remise comme avant`() {
        val serie = rv("s@1", titre = "Réunion parents", importe = true, origine = "Série du foyer")
        val r = rapprocher(listOf(serie), listOf(ligne(1, serie, titre = "Réunion annulée", modifie = true)))
        assertEquals(listOf(GesteAgenda.Ecrire(serie, 1)), r.gestes)
        assertEquals(SorteDeNote.REMIS, r.notes.single().sorte)
        assertTrue("série" in r.notes.single().texte)
    }

    @Test
    fun `sans le droit, un changement est remis et un ajout retiré`() {
        val change = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"), titre = "Autre", modifie = true)), peutModifier = false)
        assertEquals(listOf(GesteAgenda.Ecrire(rv("a"), 1)), change.gestes)
        val ajout = rapprocher(emptyList(), listOf(ligne(7, null, modifie = true)), peutModifier = false)
        assertEquals(listOf(GesteAgenda.Effacer(7)), ajout.gestes)
        assertEquals(SorteDeNote.REMIS, ajout.notes.single().sorte)
    }

    @Test
    fun `une répétition ajoutée sur le téléphone à un rendez-vous du foyer est retirée`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"), modifie = true, repete = true)))
        assertEquals(listOf(GesteAgenda.Ecrire(rv("a"), 1)), r.gestes)
    }

    @Test
    fun `quelques suppressions faites sur le téléphone partent au foyer`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a"), supprime = true)))
        assertEquals(listOf(GesteAgenda.Supprimer(rv("a"), 1)), r.gestes)
        assertTrue(r.surLeTelephone.isEmpty())
    }

    @Test
    fun `une ligne disparue sans trace compte comme supprimée`() {
        val r = rapprocher(listOf(rv("a")), emptyList(), deja = setOf("a"))
        assertEquals(listOf(GesteAgenda.Supprimer(rv("a"), null)), r.gestes)
    }

    @Test
    fun `beaucoup de suppressions d'un coup attendent une confirmation`() {
        val foyer = (1..5).map { rv("r$it") }
        val r = rapprocher(foyer, foyer.mapIndexed { i, x -> ligne(i.toLong(), x, supprime = true) })
        assertTrue(r.gestes.isEmpty(), "ni le foyer ni le téléphone ne bougent")
        assertEquals(foyer, r.suppressionsEnAttente)

        val confirmees = rapprocher(foyer, foyer.mapIndexed { i, x -> ligne(i.toLong(), x, supprime = true) }, suppressions = Suppressions.CONFIRMEES)
        assertEquals(5, confirmees.gestes.count { it is GesteAgenda.Supprimer })

        val refusees = rapprocher(foyer, foyer.mapIndexed { i, x -> ligne(i.toLong(), x, supprime = true) }, suppressions = Suppressions.REFUSEES)
        assertEquals(5, refusees.gestes.count { it is GesteAgenda.Effacer })
        assertEquals(5, refusees.gestes.count { it is GesteAgenda.Ecrire && it.idTelephone == null })
        assertEquals(foyer.map { it.id }.toSet(), refusees.surLeTelephone)
    }

    @Test
    fun `des lignes disparues en nombre attendent aussi`() {
        val foyer = (1..5).map { rv("r$it") }
        val r = rapprocher(foyer, emptyList(), deja = foyer.map { it.id }.toSet())
        assertTrue(r.gestes.isEmpty())
        assertEquals(5, r.suppressionsEnAttente.size)
    }

    @Test
    fun `une série supprimée sur le téléphone y revient`() {
        val serie = rv("s@1", importe = true, origine = "Série du foyer")
        val r = rapprocher(listOf(serie), listOf(ligne(1, serie, supprime = true)))
        assertEquals(listOf(GesteAgenda.Effacer(1), GesteAgenda.Ecrire(serie, null)), r.gestes)
        assertEquals(SorteDeNote.REMIS, r.notes.single().sorte)
    }

    @Test
    fun `un doublon sur le téléphone est retiré`() {
        val r = rapprocher(listOf(rv("a")), listOf(ligne(1, rv("a")), ligne(2, rv("a"))))
        assertEquals(listOf(GesteAgenda.Effacer(2)), r.gestes)
    }

    @Test
    fun `les durées du téléphone se lisent`() {
        assertEquals(86_400_000, dureeRfc5545("P1D"))
        assertEquals(5_400_000, dureeRfc5545("PT1H30M"))
        assertEquals(3_600_000, dureeRfc5545("P3600S"))
        assertEquals(604_800_000, dureeRfc5545("P1W"))
        assertEquals(3_600_000, dureeRfc5545("n'importe quoi"))
        assertEquals(3_600_000, dureeRfc5545(null))
    }

    @Test
    fun `une journée entière est ramenée de minuit à minuit, à l'heure d'ici`() {
        val paris = TimeZone.of("Europe/Paris")
        // Venue d'un serveur qui la range à minuit UTC.
        val rv = RendezVous(
            id = "a", titre = "Anniversaire de Léa", journeeEntiere = true,
            debut = Instant.parse("2026-12-31T00:00:00Z"), fin = Instant.parse("2027-01-01T00:00:00Z"),
        )
        val n = normaliserJourneeEntiere(rv, paris)
        assertEquals(Instant.parse("2026-12-30T23:00:00Z"), n.debut)
        assertEquals(Instant.parse("2026-12-31T23:00:00Z"), n.fin)
        assertEquals(n, normaliserJourneeEntiere(n, paris), "déjà normalisée, elle ne bouge plus")
        assertEquals(rv.copy(journeeEntiere = false), normaliserJourneeEntiere(rv.copy(journeeEntiere = false), paris))
        // Sur trois jours, à travers le passage à l'heure d'été.
        val pont = RendezVous(
            id = "b", titre = "Week-end", journeeEntiere = true,
            debut = Instant.parse("2027-03-26T23:00:00Z"), fin = Instant.parse("2027-03-29T22:00:00Z"),
        )
        assertEquals(pont, normaliserJourneeEntiere(pont, paris))
    }
}
