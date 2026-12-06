package org.myhousehold.app.agenda

import android.Manifest
import android.accounts.Account
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import org.myhousehold.app.MainActivity
import org.myhousehold.app.R
import org.myhousehold.app.donnees.BaseLocale
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.versDomaine
import org.myhousehold.core.Droit
import org.myhousehold.core.EvenementDuTelephone
import org.myhousehold.core.GesteAgenda
import org.myhousehold.core.RendezVous
import org.myhousehold.core.SorteDeNote
import org.myhousehold.core.Suppressions
import org.myhousehold.core.Visibilite
import org.myhousehold.core.dureeRfc5545
import org.myhousehold.core.normaliserJourneeEntiere
import org.myhousehold.core.rapprocher
import kotlin.time.Duration.Companion.seconds

/** Une ligne du journal « Derniers échanges ». */
data class EchangeAgenda(val sorte: SorteDeNote, val texte: String, val quand: Long)

data class EtatAgendaDuTelephone(
    val actif: Boolean = false,
    val enCours: Boolean = false,
    val derniereReussite: Long? = null,
    val combien: Int = 0,
    val erreur: String? = null,
    val visibiliteParDefaut: Visibilite = Visibilite.FOYER,
    val peutModifier: Boolean = true,
    val journal: List<EchangeAgenda> = emptyList(),
    /** Les rendez-vous supprimés d'un coup sur le téléphone, qui attendent une réponse. */
    val suppressionsEnAttente: List<String> = emptyList(),
)

/**
 * L'agenda du foyer, lié à un agenda du téléphone : un réglage de l'app,
 * propre à ce téléphone.
 *
 * L'app crée sur le téléphone un agenda à elle, au nom du foyer, et ne lit
 * ni ne modifie que celui-là. Il est local (aucun compte, rien ne part
 * chez Google) et les apps d'agenda du téléphone l'affichent à côté des
 * autres. Ce qu'on y change, Android le marque ; l'app le reprend ici et
 * le traite comme un geste fait dans l'app. Les décisions sont prises par
 * [rapprocher], dans `core`, où elles sont testées.
 */
class AgendaDuTelephone(
    private val contexte: Context,
    private val base: BaseLocale,
    private val depot: DepotFoyer,
) {
    private val stockage = contexte.getSharedPreferences("agenda_telephone", Context.MODE_PRIVATE)
    private val verrou = Mutex()
    private val resolveur get() = contexte.contentResolver

    private val _etat = MutableStateFlow(lireEtat())
    val etat: StateFlow<EtatAgendaDuTelephone> = _etat.asStateFlow()

    /** Ce que l'on répond aux suppressions en attente, pour la prochaine synchronisation. */
    private var reponse: Suppressions = Suppressions.NORMALES

    private val reveil = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    fun autorise(): Boolean = PERMISSIONS.all {
        ContextCompat.checkSelfPermission(contexte, it) == PackageManager.PERMISSION_GRANTED
    }

    // ── Cycle de vie ───────────────────────────────────────────────────

    /**
     * Tant que le processus vit : un rendez-vous changé dans l'app, ou une
     * ligne changée dans l'agenda du téléphone, relance une synchronisation.
     */
    @OptIn(FlowPreview::class)
    fun surveiller(portee: CoroutineScope) {
        creerLeCanal()
        val observateur = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reveil.tryEmit(Unit)
            }
        }
        var observe = false
        portee.launch {
            etat.map { it.actif }.collect { actif ->
                if (actif && !observe && autorise()) {
                    resolveur.registerContentObserver(Events.CONTENT_URI, true, observateur)
                    observe = true
                } else if (!actif && observe) {
                    resolveur.unregisterContentObserver(observateur)
                    observe = false
                }
            }
        }
        portee.launch {
            merge(base.rendezVous().fluxDeTous().drop(1).map { }, base.membres().flux().drop(1).map { }, reveil)
                .debounce(2.seconds)
                .collect { if (_etat.value.actif) runCatching { synchroniser() } }
        }
        if (_etat.value.actif) TravailAgendaDuTelephone.planifier(contexte)
    }

    /** Créer l'agenda sur le téléphone et y copier le foyer. */
    suspend fun lier() {
        stockage.edit().putBoolean(CLE_ACTIF, true).apply()
        _etat.update { it.copy(actif = true, erreur = null) }
        TravailAgendaDuTelephone.planifier(contexte)
        synchroniser()
    }

    /** Retirer l'agenda du téléphone. Les rendez-vous du foyer ne bougent pas. */
    suspend fun delier() = verrou.withLock {
        if (autorise()) {
            runCatching {
                trouverLAgenda()?.let { resolveur.delete(commeAdaptateur(ContentUris.withAppendedId(Calendars.CONTENT_URI, it.id)), null, null) }
            }
        }
        stockage.edit().clear().apply()
        TravailAgendaDuTelephone.annuler(contexte)
        _etat.value = lireEtat()
    }

    fun choisirVisibiliteParDefaut(visibilite: Visibilite) {
        stockage.edit().putString(CLE_VISIBILITE, visibilite.name).apply()
        _etat.update { it.copy(visibiliteParDefaut = visibilite) }
    }

    /** La réponse à « Les supprimer aussi du foyer ? ». */
    suspend fun repondreAuxSuppressions(supprimer: Boolean) {
        reponse = if (supprimer) Suppressions.CONFIRMEES else Suppressions.REFUSEES
        NotificationManagerCompat.from(contexte).cancel(ID_NOTIFICATION)
        synchroniser()
    }

    // ── La synchronisation ─────────────────────────────────────────────

    suspend fun synchroniser() = verrou.withLock {
        if (!stockage.getBoolean(CLE_ACTIF, false)) return@withLock
        if (!autorise()) {
            _etat.update { it.copy(erreur = "Android ne donne plus l’accès à l’agenda.") }
            return@withLock
        }
        _etat.update { it.copy(enCours = true) }
        try {
            val foyer = base.foyers().courant()
            if (foyer == null) {
                _etat.update { it.copy(enCours = false) }
                return@withLock
            }
            val moi = base.membres().monCompte()
            val peutModifier = moi?.versDomaine()?.statut?.permet(Droit.GERER_LES_RENDEZ_VOUS) ?: false

            val dejaCree = stockage.contains(CLE_AGENDA)
            val trouve = trouverLAgenda()
            if (trouve == null && dejaCree) {
                // On l'a retiré depuis les réglages du téléphone : la liaison
                // se coupe, sans rien supprimer au foyer.
                stockage.edit().clear().apply()
                TravailAgendaDuTelephone.annuler(contexte)
                _etat.value = lireEtat().copy(
                    erreur = "L’agenda « ${foyer.nom} » a été retiré du téléphone : la liaison est coupée. Les rendez-vous du foyer n’ont pas bougé.",
                )
                return@withLock
            }
            val agenda = if (trouve == null) {
                creerLAgenda(foyer.nom, peutModifier)
            } else {
                mettreAJourLAgenda(trouve, foyer.nom, peutModifier)
                trouve.id
            }

            val zone = TimeZone.currentSystemDefault()
            val rendezVous = base.rendezVous().tous().map { normaliserJourneeEntiere(it.versDomaine(), zone) }
            val lignes = lireLesLignes(agenda, zone)
            val r = rapprocher(
                foyer = rendezVous,
                telephone = lignes,
                dejaSurLeTelephone = stockage.getStringSet(CLE_DEJA, emptySet())!!.toSet(),
                peutModifier = peutModifier,
                moi = moi?.id,
                visibiliteParDefaut = _etat.value.visibiliteParDefaut,
                suppressions = reponse,
                nouvelId = { DepotFoyer.nouvelId() },
            )
            reponse = Suppressions.NORMALES
            for (geste in r.gestes) appliquer(geste, agenda, zone)

            val avant = _etat.value.suppressionsEnAttente
            val enAttente = r.suppressionsEnAttente.map { it.titre }
            if (enAttente.isNotEmpty() && avant.isEmpty()) notifierLesSuppressions(enAttente.size, foyer.nom)
            if (enAttente.isEmpty()) NotificationManagerCompat.from(contexte).cancel(ID_NOTIFICATION)

            val maintenant = System.currentTimeMillis()
            val journal = (r.notes.reversed().map { EchangeAgenda(it.sorte, it.texte, maintenant) } + _etat.value.journal).take(TAILLE_DU_JOURNAL)
            stockage.edit()
                .putLong(CLE_AGENDA, agenda)
                .putStringSet(CLE_DEJA, r.surLeTelephone)
                .putLong(CLE_DERNIERE, maintenant)
                .putInt(CLE_COMBIEN, r.surLeTelephone.size)
                .putString(CLE_JOURNAL, ecrireLeJournal(journal))
                .putString(CLE_EN_ATTENTE, JSONArray(enAttente).toString())
                .apply()
            _etat.update {
                it.copy(
                    enCours = false,
                    derniereReussite = maintenant,
                    combien = r.surLeTelephone.size,
                    erreur = null,
                    peutModifier = peutModifier,
                    journal = journal,
                    suppressionsEnAttente = enAttente,
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            _etat.update { it.copy(enCours = false) }
            throw e
        } catch (e: SecurityException) {
            _etat.update { it.copy(enCours = false, erreur = "Android ne donne plus l’accès à l’agenda.") }
        } catch (e: Exception) {
            _etat.update { it.copy(enCours = false, erreur = "La synchronisation a échoué : ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    private suspend fun appliquer(geste: GesteAgenda, agenda: Long, zone: TimeZone) {
        when (geste) {
            is GesteAgenda.Ecrire -> ecrire(geste.rendezVous, geste.idTelephone, agenda, zone)
            is GesteAgenda.Effacer -> resolveur.delete(ligne(geste.idTelephone), null, null)
            is GesteAgenda.Garder -> resolveur.update(ligne(geste.idTelephone), ContentValues().apply { put(Events.DIRTY, 0) }, null, null)
            is GesteAgenda.Creer -> {
                depot.enregistrerRendezVous(geste.rendezVous)
                ecrire(geste.rendezVous, geste.idTelephone, agenda, zone)
            }
            is GesteAgenda.Modifier -> {
                depot.enregistrerRendezVous(geste.rendezVous)
                ecrire(geste.rendezVous, geste.idTelephone, agenda, zone)
            }
            is GesteAgenda.Supprimer -> {
                depot.supprimerRendezVous(geste.rendezVous.id)
                geste.idTelephone?.let { resolveur.delete(ligne(it), null, null) }
            }
        }
    }

    // ── L'agenda lui-même ──────────────────────────────────────────────

    /** L'agenda de l'app sur le téléphone : son identifiant, son nom affiché, son niveau d'accès. */
    private data class AgendaTrouve(val id: Long, val nom: String?, val acces: Int)

    private fun trouverLAgenda(): AgendaTrouve? {
        resolveur.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.CALENDAR_ACCESS_LEVEL),
            "${Calendars.ACCOUNT_NAME} = ? AND ${Calendars.ACCOUNT_TYPE} = ? AND ${Calendars.NAME} = ?",
            arrayOf(COMPTE.name, COMPTE.type, NOM_INTERNE),
            null,
        )?.use { if (it.moveToFirst()) return AgendaTrouve(it.getLong(0), it.getString(1), it.getInt(2)) }
        return null
    }

    private fun valeursDeLAgenda(nom: String, peutModifier: Boolean) = ContentValues().apply {
        put(Calendars.CALENDAR_DISPLAY_NAME, nom)
        // Sans le droit, les apps d'agenda le montrent en lecture seule.
        put(
            Calendars.CALENDAR_ACCESS_LEVEL,
            if (peutModifier) Calendars.CAL_ACCESS_OWNER else Calendars.CAL_ACCESS_READ,
        )
    }

    private fun creerLAgenda(nom: String, peutModifier: Boolean): Long {
        val valeurs = valeursDeLAgenda(nom, peutModifier).apply {
            put(Calendars.ACCOUNT_NAME, COMPTE.name)
            put(Calendars.ACCOUNT_TYPE, COMPTE.type)
            put(Calendars.NAME, NOM_INTERNE)
            put(Calendars.OWNER_ACCOUNT, COMPTE.name)
            put(Calendars.CALENDAR_COLOR, COULEUR)
            put(Calendars.VISIBLE, 1)
            put(Calendars.SYNC_EVENTS, 1)
            put(Calendars.CALENDAR_TIME_ZONE, TimeZone.currentSystemDefault().id)
            put(Calendars.ALLOWED_AVAILABILITY, "${Events.AVAILABILITY_BUSY},${Events.AVAILABILITY_FREE}")
            put(Calendars.ALLOWED_REMINDERS, "${CalendarContract.Reminders.METHOD_ALERT}")
        }
        val uri = resolveur.insert(commeAdaptateur(Calendars.CONTENT_URI), valeurs)
            ?: error("Android n’a pas créé l’agenda.")
        return ContentUris.parseId(uri)
    }

    /**
     * Seulement si le nom du foyer ou le droit a changé : toute écriture dans
     * les agendas réveille ceux qui les observent, nous compris. Une
     * synchronisation qui n'a rien à faire ne doit rien écrire.
     */
    private fun mettreAJourLAgenda(agenda: AgendaTrouve, nom: String, peutModifier: Boolean) {
        val acces = if (peutModifier) Calendars.CAL_ACCESS_OWNER else Calendars.CAL_ACCESS_READ
        if (agenda.nom == nom && agenda.acces == acces) return
        resolveur.update(
            commeAdaptateur(ContentUris.withAppendedId(Calendars.CONTENT_URI, agenda.id)),
            valeursDeLAgenda(nom, peutModifier), null, null,
        )
    }

    // ── Les lignes ─────────────────────────────────────────────────────

    private fun lireLesLignes(agenda: Long, zone: TimeZone): List<EvenementDuTelephone> {
        val colonnes = arrayOf(
            Events._ID, Events._SYNC_ID, Events.TITLE, Events.EVENT_LOCATION, Events.DTSTART, Events.DTEND,
            Events.DURATION, Events.ALL_DAY, Events.ACCESS_LEVEL, Events.RRULE, Events.RDATE, Events.ORIGINAL_ID,
            Events.DIRTY, Events.DELETED,
        )
        val lignes = mutableListOf<EvenementDuTelephone>()
        resolveur.query(
            commeAdaptateur(Events.CONTENT_URI), colonnes,
            "${Events.CALENDAR_ID} = ?", arrayOf(agenda.toString()), null,
        )?.use { c ->
            while (c.moveToNext()) {
                val journee = c.getInt(7) == 1
                val dtDebut = c.getLong(4)
                val dtFin = if (c.isNull(5)) dtDebut + dureeRfc5545(c.getString(6)) else c.getLong(5)
                val (debut, fin) = if (journee) {
                    // Une journée entière se range à minuit UTC sur le téléphone ;
                    // le foyer la compte de minuit à minuit, à l'heure d'ici.
                    val jour = Instant.fromEpochMilliseconds(dtDebut).toLocalDateTime(TimeZone.UTC).date
                    val dernier = Instant.fromEpochMilliseconds(maxOf(dtFin, dtDebut + 1) - 1).toLocalDateTime(TimeZone.UTC).date
                    jour.atStartOfDayIn(zone) to dernier.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
                } else {
                    Instant.fromEpochMilliseconds(dtDebut) to Instant.fromEpochMilliseconds(maxOf(dtFin, dtDebut))
                }
                lignes += EvenementDuTelephone(
                    idTelephone = c.getLong(0),
                    idFoyer = c.getString(1)?.ifBlank { null },
                    titre = c.getString(2).orEmpty(),
                    lieu = c.getString(3)?.ifBlank { null },
                    debut = debut,
                    fin = fin,
                    journeeEntiere = journee,
                    prive = c.getInt(8) == Events.ACCESS_PRIVATE || c.getInt(8) == Events.ACCESS_CONFIDENTIAL,
                    repete = !c.getString(9).isNullOrBlank() || !c.getString(10).isNullOrBlank() || !c.isNull(11),
                    modifie = c.getInt(12) == 1,
                    supprime = c.getInt(13) == 1,
                )
            }
        }
        return lignes
    }

    private fun ecrire(rv: RendezVous, idTelephone: Long?, agenda: Long, zone: TimeZone) {
        val valeurs = ContentValues().apply {
            put(Events.CALENDAR_ID, agenda)
            put(Events._SYNC_ID, rv.id)
            put(Events.TITLE, rv.titre)
            put(Events.EVENT_LOCATION, rv.lieu)
            put(Events.ACCESS_LEVEL, if (rv.visibilite == Visibilite.PRIVE) Events.ACCESS_PRIVATE else Events.ACCESS_DEFAULT)
            put(Events.AVAILABILITY, Events.AVAILABILITY_BUSY)
            put(Events.DIRTY, 0)
            put(Events.RRULE, null as String?)
            put(Events.RDATE, null as String?)
            put(Events.DURATION, null as String?)
            if (rv.journeeEntiere) {
                val jour = rv.debut.toLocalDateTime(zone).date
                val fin = maxOf(Instant.fromEpochMilliseconds(rv.fin.toEpochMilliseconds() - 1).toLocalDateTime(zone).date, jour)
                put(Events.ALL_DAY, 1)
                put(Events.EVENT_TIMEZONE, "UTC")
                put(Events.DTSTART, minuitUtc(jour))
                put(Events.DTEND, minuitUtc(fin.plus(DatePeriod(days = 1))))
            } else {
                put(Events.ALL_DAY, 0)
                put(Events.EVENT_TIMEZONE, zone.id)
                put(Events.DTSTART, rv.debut.toEpochMilliseconds())
                put(Events.DTEND, maxOf(rv.fin, rv.debut).toEpochMilliseconds())
            }
        }
        if (idTelephone == null) {
            resolveur.insert(commeAdaptateur(Events.CONTENT_URI), valeurs)
        } else {
            resolveur.update(ligne(idTelephone), valeurs, null, null)
        }
    }

    private fun ligne(id: Long): Uri = commeAdaptateur(ContentUris.withAppendedId(Events.CONTENT_URI, id))

    // ── Notification ───────────────────────────────────────────────────

    private fun creerLeCanal() {
        val canal = NotificationChannel(CANAL, "Agenda du téléphone", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Quand beaucoup de rendez-vous disparaissent d’un coup de l’agenda du téléphone."
        }
        contexte.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    private fun notifierLesSuppressions(combien: Int, nomDuFoyer: String) {
        val gestionnaire = NotificationManagerCompat.from(contexte)
        if (!gestionnaire.areNotificationsEnabled()) return
        val ouvrir = PendingIntent.getActivity(
            contexte, ID_NOTIFICATION,
            Intent(contexte, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_AGENDA, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(contexte, CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$combien rendez-vous supprimés sur le téléphone")
            .setContentText("Les supprimer aussi pour tout le foyer ? Rien ne bouge tant que vous n’avez pas répondu.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Ils ont disparu d’un coup de l’agenda « $nomDuFoyer ». Les supprimer aussi pour tout le foyer ? " +
                        "Rien ne bouge tant que vous n’avez pas répondu.",
                ),
            )
            .setContentIntent(ouvrir)
            .setAutoCancel(true)
            .build()
        try {
            gestionnaire.notify(ID_NOTIFICATION, notification)
        } catch (_: SecurityException) {
            // Notifications refusées : la question attend dans l'app.
        }
    }

    // ── Préférences ────────────────────────────────────────────────────

    private fun lireEtat() = EtatAgendaDuTelephone(
        actif = stockage.getBoolean(CLE_ACTIF, false),
        derniereReussite = stockage.getLong(CLE_DERNIERE, 0L).takeIf { it > 0 },
        combien = stockage.getInt(CLE_COMBIEN, 0),
        visibiliteParDefaut = stockage.getString(CLE_VISIBILITE, null)
            ?.let { nom -> Visibilite.entries.firstOrNull { it.name == nom } } ?: Visibilite.FOYER,
        journal = lireLeJournal(stockage.getString(CLE_JOURNAL, null)),
        suppressionsEnAttente = stockage.getString(CLE_EN_ATTENTE, null)?.let { texte ->
            runCatching { JSONArray(texte).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull()
        } ?: emptyList(),
    )

    private fun ecrireLeJournal(journal: List<EchangeAgenda>): String = JSONArray(
        journal.map { JSONObject().put("sorte", it.sorte.name).put("texte", it.texte).put("quand", it.quand) },
    ).toString()

    private fun lireLeJournal(texte: String?): List<EchangeAgenda> = runCatching {
        val a = JSONArray(texte ?: return emptyList())
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val sorte = SorteDeNote.entries.firstOrNull { it.name == o.optString("sorte") } ?: return@mapNotNull null
            EchangeAgenda(sorte, o.getString("texte"), o.getLong("quand"))
        }
    }.getOrDefault(emptyList())

    companion object {
        val PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

        /** Un compte local : il n'existe que sur ce téléphone, rien ne se synchronise ailleurs. */
        private val COMPTE = Account("MyHousehold", CalendarContract.ACCOUNT_TYPE_LOCAL)
        private const val NOM_INTERNE = "myhousehold-foyer"
        /** Le vert du foyer. */
        private const val COULEUR = 0xFF0F766E.toInt()

        private const val CANAL = "agenda_telephone"
        private const val ID_NOTIFICATION = 4207
        private const val TAILLE_DU_JOURNAL = 20

        private const val CLE_ACTIF = "actif"
        private const val CLE_AGENDA = "agenda"
        private const val CLE_DEJA = "deja_sur_le_telephone"
        private const val CLE_DERNIERE = "derniere_reussite"
        private const val CLE_COMBIEN = "combien"
        private const val CLE_JOURNAL = "journal"
        private const val CLE_VISIBILITE = "visibilite_par_defaut"
        private const val CLE_EN_ATTENTE = "suppressions_en_attente"

        private fun commeAdaptateur(uri: Uri): Uri = uri.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME, COMPTE.name)
            .appendQueryParameter(Calendars.ACCOUNT_TYPE, COMPTE.type)
            .build()

        private fun minuitUtc(jour: LocalDate): Long = jour.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    }
}
