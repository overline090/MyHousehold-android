package org.myhousehold.app.donnees

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.core.Avancement
import org.myhousehold.core.EtatOccurrence
import org.myhousehold.core.FoisPassee
import org.myhousehold.core.avancement
import org.myhousehold.core.dernieresFois
import org.myhousehold.core.EtatTacheDeFond
import org.myhousehold.core.EtatTacheLongue
import org.myhousehold.core.etatLongue
import org.myhousehold.core.joursTravailles
import org.myhousehold.core.saisieDuJour
import kotlinx.datetime.atStartOfDayIn
import kotlinx.coroutines.flow.distinctUntilChanged
import org.myhousehold.core.Foyer
import org.myhousehold.core.GroupeDeTaches
import org.myhousehold.core.Membre
import org.myhousehold.core.Occurrence
import org.myhousehold.core.RendezVous
import org.myhousehold.core.SorteDeTache
import org.myhousehold.core.Tache
import org.myhousehold.core.assigneDeRang
import org.myhousehold.core.etatDeFond
import org.myhousehold.core.genererOccurrences
import java.util.UUID

/** Une tâche, et ce qu'il faut savoir d'elle pour l'afficher. */
data class TacheAffichee(
    val tache: Tache,
    val groupe: GroupeDeTaches?,
    val etatDeFond: EtatTacheDeFond?,
    val prochaineEcheance: LocalDate?,
    val prochainAssigne: Membre?,
    /** Où en est une tâche datée aujourd'hui : à faire, faite, prochaine fois… */
    val avancement: Avancement = Avancement.Rien,
    /** Les membres du foyer, pour dire qui a fait et à qui c'est le tour. */
    val membres: Map<String, Membre> = emptyMap(),
    /** Tâche longue : où elle en est. */
    val etatLongue: EtatTacheLongue? = null,
    /** Tâche longue : les jours où quelqu'un y a travaillé, au fuseau du foyer. */
    val joursTravailles: List<LocalDate> = emptyList(),
    /** Tâche longue : ma saisie d'aujourd'hui, s'il y en a une. */
    val monJour: Occurrence? = null,
)

/** Une tâche ouverte : elle, ses échéances, et le foyer pour nommer les gens. */
data class FicheDeTache(
    val affichee: TacheAffichee,
    val dernieresFois: List<FoisPassee>,
    val prochaines: List<Occurrence>,
    /** Tâche longue : toutes ses saisies, la plus récente d'abord. */
    val journal: List<Occurrence> = emptyList(),
)

/** Une échéance, et la tâche dont elle vient. */
data class OccurrenceAffichee(
    val occurrence: Occurrence,
    val tache: Tache,
    val groupe: GroupeDeTaches?,
    val assigne: Membre?,
)

/**
 * Le foyer, vu par l'app.
 *
 * Il fonctionne **sans serveur** : les échéances sont déroulées ici, par
 * le même moteur que celui du serveur, et les complétions sont des faits
 * datés en base. Quand un serveur arrivera, il recevra tout cela tel
 * quel — c'est pour ça que la file des mutations existe déjà.
 */
/** Jusqu'où l'on remonte pour dire si une tâche est en retard, et raconter ses dernières fois. */
private const val JOURS_D_AVANCEMENT = 120

class DepotFoyer(private val base: BaseLocale, private val file: FileDEnvoi) {

    val foyer: Flow<Foyer?> = base.foyers().flux().map { it?.versDomaine() }
    val membres: Flow<List<Membre>> = base.membres().flux().map { liste -> liste.map { it.versDomaine() } }
    val moi: Flow<Membre?> = base.membres().moi().map { it?.versDomaine() }
    val groupes: Flow<List<GroupeDeTaches>> =
        base.groupes().flux().map { liste -> liste.map { it.versDomaine() } }

    /** Toutes les tâches, prêtes à afficher : groupe, état, prochaine fois. */
    fun taches(aujourdHui: LocalDate): Flow<List<TacheAffichee>> = combine(
        tachesSansAvancement(aujourdHui),
        base.occurrences().fluxRecentes(aujourdHui.minus(DatePeriod(days = JOURS_D_AVANCEMENT)).toString()),
        base.foyers().flux().map { it?.fuseau }.distinctUntilChanged(),
        base.membres().moi().map { it?.id }.distinctUntilChanged(),
    ) { taches, occurrences, fuseau, moi ->
        val parTache = occurrences.groupBy { it.tacheId }
        val zone = fuseau?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: TimeZone.currentSystemDefault()
        taches.map { affichee ->
            val tache = affichee.tache
            val liste = parTache[tache.id].orEmpty().map { it.versDomaine() }
            when (tache.sorte) {
                SorteDeTache.LONGUE -> affichee.copy(
                    etatLongue = etatLongue(tache.debutSerie, tache.dateLimite, tache.termineeLe, aujourdHui),
                    joursTravailles = joursTravailles(liste, zone),
                    monJour = saisieDuJour(liste, moi, aujourdHui, zone),
                )
                // Une tâche de fond qui commence plus tard : avant, elle attend ;
                // jamais faite, son délai court depuis ce jour.
                SorteDeTache.DE_FOND -> if (tache.debutSerie == null) affichee else affichee.copy(
                    etatDeFond = etatDeFond(
                        derniereFois = liste.filter { it.etat == EtatOccurrence.FAITE }.mapNotNull { it.faiteLe }.maxOrNull(),
                        delai = tache.delaiMaximum,
                        seuilAlerte = tache.seuilAlerte,
                        maintenant = maintenant(),
                        debut = tache.debutSerie.atStartOfDayIn(zone),
                    ),
                )
                else -> affichee.copy(avancement = avancement(tache.sorte, liste, aujourdHui, tache.debutSerie))
            }
        }
    }

    /** Une tâche, pour la fiche : son avancement, ses dernières et prochaines fois. */
    fun fiche(tacheId: String, aujourdHui: LocalDate): Flow<FicheDeTache?> = combine(
        taches(aujourdHui),
        base.occurrences().fluxDeLaTache(tacheId),
    ) { taches, occurrences ->
        val affichee = taches.firstOrNull { it.tache.id == tacheId } ?: return@combine null
        val liste = occurrences.map { it.versDomaine() }
        FicheDeTache(
            affichee = affichee,
            dernieresFois = dernieresFois(liste, aujourdHui),
            prochaines = liste.filter { o -> o.jour?.let { it > aujourdHui } == true && o.etat == EtatOccurrence.A_FAIRE }
                .sortedBy { it.jour }
                .take(3),
            journal = if (affichee.tache.sorte == SorteDeTache.LONGUE) {
                liste.filter { it.etat == EtatOccurrence.FAITE && it.faiteLe != null }.sortedByDescending { it.faiteLe }
            } else {
                emptyList()
            },
        )
    }

    private fun tachesSansAvancement(aujourdHui: LocalDate): Flow<List<TacheAffichee>> = combine(
        base.taches().flux(),
        base.groupes().flux(),
        base.membres().flux(),
        base.occurrences().fluxDesDernieresFois(),
        base.occurrences().fluxDesProchainesEcheances(aujourdHui.toString()),
    ) { taches, groupes, membres, dernieresFois, prochaines ->
        val parGroupe = groupes.associateBy { it.id }
        val parMembre = membres.associateBy { it.id }
        val derniere = dernieresFois.associate { it.tacheId to it.instant }
        val prochaine = prochaines.associateBy { it.tacheId }
        val maintenant = maintenant()

        taches.map { entite ->
            val tache = entite.versDomaine()
            TacheAffichee(
                tache = tache,
                groupe = tache.groupeId?.let { parGroupe[it]?.versDomaine() },
                etatDeFond = if (tache.sorte == SorteDeTache.DE_FOND) {
                    etatDeFond(
                        derniereFois = derniere[tache.id]?.let { Instant.fromEpochMilliseconds(it) },
                        delai = tache.delaiMaximum,
                        seuilAlerte = tache.seuilAlerte,
                        maintenant = maintenant,
                    )
                } else {
                    null
                },
                prochaineEcheance = prochaine[tache.id]?.jour
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                prochainAssigne = prochaine[tache.id]?.assigneId
                    ?.let { parMembre[it]?.versDomaine() },
                membres = parMembre.mapValues { it.value.versDomaine() },
            )
        }
    }

    fun occurrencesDe(du: LocalDate, au: LocalDate): Flow<List<OccurrenceAffichee>> = combine(
        base.occurrences().fluxSurLaPeriode(du.toString(), au.toString()),
        base.taches().flux(),
        base.groupes().flux(),
        base.membres().flux(),
    ) { occurrences, taches, groupes, membres ->
        val parTache = taches.associateBy { it.id }
        val parGroupe = groupes.associateBy { it.id }
        val parMembre = membres.associateBy { it.id }

        occurrences.mapNotNull { entite ->
            val tache = parTache[entite.tacheId]?.versDomaine() ?: return@mapNotNull null
            OccurrenceAffichee(
                occurrence = entite.versDomaine(),
                tache = tache,
                groupe = tache.groupeId?.let { parGroupe[it]?.versDomaine() },
                assigne = entite.assigneId?.let { parMembre[it]?.versDomaine() },
            )
        }
    }

    fun historiqueDe(tacheId: String): Flow<List<Occurrence>> =
        base.occurrences().fluxDeLaTache(tacheId).map { liste -> liste.map { it.versDomaine() } }

    fun rendezVous(du: Instant, au: Instant): Flow<List<RendezVous>> =
        base.rendezVous().fluxSurLaPeriode(du.toEpochMilliseconds(), au.toEpochMilliseconds())
            .map { liste -> liste.map { it.versDomaine() } }

    val mutationsEnAttente: Flow<Int> = base.mutations().combien()

    suspend fun monCompte(): Membre? = base.membres().monCompte()?.versDomaine()

    // ── Première ouverture ─────────────────────────────────────────────

    /**
     * Commencer seul : un foyer local, et le compte de la personne qui
     * tient le téléphone. Aucune adresse à saisir, aucun compte à créer
     * — exiger un serveur avant de pouvoir essayer l'app condamne l'app.
     */
    suspend fun commencerSeul(
        nomDuFoyer: String,
        prenom: String,
        nom: String,
        dateDeNaissance: LocalDate? = null,
        photo: String? = null,
    ) {
        val maintenant = maintenant().toEpochMilliseconds()

        base.foyers().enregistrer(
            FoyerEntite(
                id = nouvelId(),
                nom = nomDuFoyer.trim().ifBlank { "Mon foyer" },
                fuseau = TimeZone.currentSystemDefault().id,
                premierJourDeSemaine = 1,
                local = true,
            ),
        )

        base.membres().enregistrer(
            MembreEntite(
                id = nouvelId(),
                prenom = prenom.trim().ifBlank { "Moi" },
                nom = nom.trim(),
                dateDeNaissance = dateDeNaissance?.toString(),
                photo = photo,
                statutId = "local-administrateur",
                statutNom = "Administrateur",
                // Seul chez soi, on a tous les droits. Ils reprendront
                // leur sens le jour où un serveur arrivera.
                droits = org.myhousehold.core.Droit.entries.joinToString(",") { it.name },
                couleur = "#0F766E",
                moi = true,
            ),
        )

        // Rien d'autre : pas de tâches d'exemple. Un foyer qui s'ouvre
        // sur les corvées de quelqu'un d'autre commence mal.
        materialiser(maintenant)
    }

    // ── Profil ─────────────────────────────────────────────────────────

    /** Rend l'ancienne photo, que l'écran efface des fichiers. */
    suspend fun changerMaPhoto(photo: String?): String? {
        val moi = base.membres().monCompte() ?: return null
        base.membres().enregistrer(moi.copy(photo = photo))
        return moi.photo
    }

    /** Son nom, son prénom, sa date de naissance : envoyés au serveur s'il y en a un. */
    suspend fun envoyerMonProfil(prenom: String, nom: String, dateDeNaissance: String?, couleur: String? = null) {
        file.appel(
            "PATCH", "/users/me",
            org.json.JSONObject().put("firstName", prenom)
                .apply { if (nom.isNotBlank()) put("lastName", nom) }
                .put("birthDate", dateDeNaissance ?: org.json.JSONObject.NULL)
                // Sans elle, la couleur choisie ici serait reprise par celle du serveur.
                .apply { couleur?.let { put("avatarColor", it) } },
        )
    }

    // ── Rendez-vous ────────────────────────────────────────────────────

    suspend fun rendezVousParId(id: String): RendezVous? = base.rendezVous().parId(id)?.versDomaine()

    suspend fun enregistrerRendezVous(rendezVous: RendezVous) {
        val entite = rendezVous.versEntite(maintenant().toEpochMilliseconds())
        base.rendezVous().enregistrer(entite)
        if (!entite.importe) file.enregistrer("/appointments/${entite.id}", "/appointments", entite.id, entite.versServeur())
    }

    suspend fun supprimerRendezVous(id: String) {
        val entite = base.rendezVous().parId(id)
        base.rendezVous().supprimer(id)
        if (entite?.importe != true) file.appel("DELETE", "/appointments/$id")
    }

    // ── Tâches ─────────────────────────────────────────────────────────

    suspend fun enregistrer(tache: Tache) {
        val maintenant = maintenant()
        val entite = tache.versEntite(maintenant.toEpochMilliseconds())
        base.taches().enregistrer(entite)
        file.enregistrer("/tasks/${entite.id}", "/tasks", entite.id, entite.versServeur())
        // Les échéances à venir suivent la nouvelle règle ; le passé
        // reste tel qu'il a été vécu.
        base.occurrences().oublierLesSuivantes(tache.id, maintenant.toEpochMilliseconds())
        materialiserLaTache(tache, maintenant)
    }

    /** Changer seulement les détails — cocher une case — sans toucher aux échéances. */
    suspend fun changerDetails(tacheId: String, details: String?) {
        val entite = base.taches().parId(tacheId) ?: return
        base.taches().enregistrer(entite.copy(description = details, modifieeLe = maintenant().toEpochMilliseconds()))
        file.appel("PATCH", "/tasks/$tacheId", org.json.JSONObject().put("description", details ?: org.json.JSONObject.NULL))
    }

    suspend fun supprimerTache(tacheId: String) {
        base.taches().supprimer(tacheId, maintenant().toEpochMilliseconds())
        file.appel("DELETE", "/tasks/$tacheId")
    }

    suspend fun enregistrerGroupe(groupe: GroupeDeTaches) {
        val entite = groupe.versEntite()
        base.groupes().enregistrer(entite)
        file.enregistrer("/task-groups/${entite.id}", "/task-groups", entite.id, entite.versServeur())
    }

    /** Les tâches du groupe sont détachées, jamais supprimées. */
    suspend fun supprimerGroupe(groupeId: String) {
        base.taches().detacherDuGroupe(groupeId)
        base.groupes().supprimer(groupeId)
        file.appel("DELETE", "/task-groups/$groupeId")
    }

    // ── Faire, défaire ─────────────────────────────────────────────────

    suspend fun cocher(occurrenceId: String, quand: Instant = maintenant()) {
        val occurrence = base.occurrences().parId(occurrenceId) ?: return
        base.occurrences().enregistrer(
            occurrence.copy(
                etat = EtatOccurrence.FAITE.name,
                faiteLe = quand.toEpochMilliseconds(),
                faiteParId = base.membres().monCompte()?.id,
                modifieeLe = maintenant().toEpochMilliseconds(),
            ),
        )
        file.echeance(
            occurrenceId, occurrence.tacheId, occurrence.jour, "complete",
            org.json.JSONObject().put("completedAt", quand.toString()),
        )
    }

    /** Décocher efface la complétion, elle n'en ajoute pas une seconde. */
    suspend fun decocher(occurrenceId: String) {
        val occurrence = base.occurrences().parId(occurrenceId) ?: return

        // Une tâche de fond n'a pas d'échéance à laquelle revenir : son
        // occurrence n'était qu'un fait daté, qui disparaît avec lui.
        if (occurrence.jour == null) {
            base.occurrences().supprimer(occurrenceId)
            // Sur le serveur : la saisie quitte le journal de la tâche de fond.
            file.appel("DELETE", "/tasks/${occurrence.tacheId}/done/$occurrenceId")
            return
        }

        base.occurrences().enregistrer(
            occurrence.copy(
                etat = EtatOccurrence.A_FAIRE.name,
                faiteLe = null,
                faiteParId = null,
                modifieeLe = maintenant().toEpochMilliseconds(),
            ),
        )
        file.echeance(occurrenceId, occurrence.tacheId, occurrence.jour, "uncomplete", org.json.JSONObject())
    }

    suspend fun passerSonTour(occurrenceId: String, note: String?) {
        val occurrence = base.occurrences().parId(occurrenceId) ?: return
        base.occurrences().enregistrer(
            occurrence.copy(
                etat = EtatOccurrence.PASSEE.name,
                note = note?.ifBlank { null },
                modifieeLe = maintenant().toEpochMilliseconds(),
            ),
        )
        file.echeance(
            occurrenceId, occurrence.tacheId, occurrence.jour, "skip",
            org.json.JSONObject().apply { note?.ifBlank { null }?.let { put("note", it) } },
        )
    }

    /**
     * Déclarer une tâche de fond faite. Chaque fois crée une entrée au
     * journal : deux saisies sont deux faits, et c'est ce qui rend la
     * correction possible sans rien écraser.
     */
    suspend fun faireTacheDeFond(tacheId: String, quand: Instant = maintenant(), note: String? = null) {
        val id = nouvelId()
        file.appel(
            "POST", "/tasks/$tacheId/done",
            org.json.JSONObject().put("id", id).put("completedAt", quand.toString())
                .apply { note?.ifBlank { null }?.let { put("note", it) } },
        )
        base.occurrences().enregistrer(
            OccurrenceEntite(
                id = id,
                tacheId = tacheId,
                jour = null,
                echeance = null,
                etat = EtatOccurrence.FAITE.name,
                faiteLe = quand.toEpochMilliseconds(),
                faiteParId = base.membres().monCompte()?.id,
                note = note?.ifBlank { null },
                modifieeLe = maintenant().toEpochMilliseconds(),
            ),
        )
    }

    // ── Tâches longues ─────────────────────────────────────────────────

    /**
     * « Fait aujourd'hui » : une saisie par personne et par jour. La refaire
     * le même jour ne change que la note — c'est aussi ce que fait le serveur.
     */
    suspend fun noterUnJour(tacheId: String, note: String?) {
        val zone = zoneDuFoyer()
        val quand = maintenant()
        val moi = base.membres().monCompte()?.id
        val existante = base.occurrences().deLaTache(tacheId)
            .map { it.versDomaine() }
            .let { saisieDuJour(it, moi, quand.toLocalDateTime(zone).date, zone) }
        if (existante != null) {
            changerNote(tacheId, existante.id, note)
            return
        }
        faireTacheDeFond(tacheId, quand, note)
    }

    /** La note d'une saisie : vide, plus de note. */
    suspend fun changerNote(tacheId: String, saisieId: String, note: String?) {
        val saisie = base.occurrences().parId(saisieId) ?: return
        val texte = note?.trim()?.ifBlank { null }
        base.occurrences().enregistrer(saisie.copy(note = texte, modifieeLe = maintenant().toEpochMilliseconds()))
        file.appel("PATCH", "/tasks/$tacheId/done/$saisieId", org.json.JSONObject().put("note", texte ?: org.json.JSONObject.NULL))
    }

    /** Terminée : elle quitte « En cours » avec son journal, et se reprend. */
    suspend fun terminer(tacheId: String) {
        val entite = base.taches().parId(tacheId) ?: return
        val quand = maintenant()
        base.taches().enregistrer(entite.copy(termineeLe = quand.toEpochMilliseconds(), modifieeLe = quand.toEpochMilliseconds()))
        file.appel("POST", "/tasks/$tacheId/finish", org.json.JSONObject().put("finishedAt", quand.toString()))
    }

    suspend fun reprendre(tacheId: String) {
        val entite = base.taches().parId(tacheId) ?: return
        base.taches().enregistrer(entite.copy(termineeLe = null, modifieeLe = maintenant().toEpochMilliseconds()))
        file.appel("POST", "/tasks/$tacheId/reopen")
    }

    // ── Matérialisation ────────────────────────────────────────────────

    /**
     * Crée les échéances manquantes des tâches actives, de deux
     * semaines en arrière à deux mois en avant.
     *
     * Le passé est rattrapé au cas où le téléphone est resté éteint :
     * une tâche de mardi doit exister pour pouvoir être cochée jeudi.
     * L'opération est **rejouable** — l'unicité `(tache, jour)` fait que
     * la relancer ne crée rien en double.
     */
    suspend fun materialiser(instant: Long = maintenant().toEpochMilliseconds()) {
        val quand = Instant.fromEpochMilliseconds(instant)
        base.taches().actives().forEach { entite ->
            materialiserLaTache(entite.versDomaine(), quand)
        }
    }

    private suspend fun materialiserLaTache(tache: Tache, maintenant: Instant) {
        if (!tache.active) return

        val zone = zoneDuFoyer()
        val aujourdHui = maintenant.toLocalDateTime(zone).date

        when (tache.sorte) {
            // Une tâche de fond n'a pas d'échéance : son état se dérive
            // de la dernière fois qu'elle a été faite.
            SorteDeTache.DE_FOND -> return

            // Une tâche longue non plus : ses saisies sont les jours de travail.
            SorteDeTache.LONGUE -> return

            SorteDeTache.PONCTUELLE -> {
                if (base.occurrences().combienPourLaTache(tache.id) > 0) return
                base.occurrences().ajouterSiAbsentes(
                    listOf(
                        OccurrenceEntite(
                            id = nouvelId(),
                            tacheId = tache.id,
                            jour = tache.dateLimite?.toString(),
                            echeance = tache.dateLimite?.let {
                                org.myhousehold.core.echeanceDe(it, null, zone).toEpochMilliseconds()
                            },
                            assigneId = tache.participants.firstOrNull(),
                            modifieeLe = maintenant.toEpochMilliseconds(),
                        ),
                    ),
                )
            }

            SorteDeTache.RECURRENTE -> {
                val repetition = tache.repetition ?: return
                val occurrences = genererOccurrences(
                    repetition = repetition,
                    debutSerie = tache.debutSerie ?: aujourdHui,
                    finSerie = tache.finSerie,
                    fenetreDebut = aujourdHui.minus(DatePeriod(days = JOURS_EN_ARRIERE)),
                    fenetreFin = aujourdHui.plus(DatePeriod(days = JOURS_EN_AVANT)),
                    heure = tache.heure,
                    zone = zone,
                )

                base.occurrences().ajouterSiAbsentes(
                    occurrences.map { occurrence ->
                        OccurrenceEntite(
                            id = nouvelId(),
                            tacheId = tache.id,
                            jour = occurrence.jour.toString(),
                            echeance = occurrence.echeance.toEpochMilliseconds(),
                            assigneId = assigneDeRang(
                                tache.modeAssignation,
                                tache.participants,
                                occurrence.rang,
                            ),
                            modifieeLe = maintenant.toEpochMilliseconds(),
                        )
                    },
                )
            }
        }
    }

    suspend fun zoneDuFoyer(): TimeZone =
        base.foyers().courant()?.fuseau?.let { runCatching { TimeZone.of(it) }.getOrNull() }
            ?: TimeZone.currentSystemDefault()

    private fun maintenant(): Instant = Instant.fromEpochMilliseconds(System.currentTimeMillis())

    companion object {
        const val JOURS_EN_ARRIERE = 14
        const val JOURS_EN_AVANT = 60

        fun nouvelId(): String = UUID.randomUUID().toString()
    }
}
