package org.myhousehold.app.rappels

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.app.MainActivity
import org.myhousehold.app.R
import org.myhousehold.app.donnees.BaseLocale
import org.myhousehold.app.donnees.DepotSante
import org.myhousehold.app.donnees.versDomaine
import org.myhousehold.core.Sante

/**
 * Les rappels du plugin Santé, sur ce téléphone seulement.
 *
 * Boire : un rappel **seulement en retard** sur le rythme de la journée,
 * jamais hors de la journée réglée, jamais plus souvent que l'écart
 * choisi — et jamais une fois l'objectif atteint. Chaque verre ajouté
 * recalcule le suivant.
 *
 * Sport : chaque rappel sonne à son heure, les jours choisis, avec « OK »,
 * « Dans 30 min » et « Pas aujourd'hui ».
 *
 * Deux alarmes au plus : la prochaine pour boire, la prochaine pour le sport.
 */
class RappelsSante(
    private val contexte: Context,
    private val base: BaseLocale,
    private val sante: DepotSante,
) {
    private val verrou = Mutex()

    @OptIn(FlowPreview::class)
    fun surveiller(portee: CoroutineScope) {
        creerLesCanaux()
        portee.launch {
            merge(
                sante.actif.map { },
                sante.reglages.map { },
                sante.boissons().map { },
                sante.rappels.map { },
                base.membres().moi().map { },
            ).debounce(1_000).collect { runCatching { traiter() } }
        }
    }

    /** Fait partir ce qui est dû, pose les prochaines alarmes. */
    suspend fun traiter() = verrou.withLock {
        val actif = sante.actif.first()
        if (!actif) {
            annuler(ACTION_EAU)
            annuler(ACTION_SPORT)
            NotificationManagerCompat.from(contexte).cancel(TAG_EAU, ID)
            return@withLock
        }
        val zone = TimeZone.currentSystemDefault()
        val maintenant = Clock.System.now()
        traiterEau(maintenant, zone)
        traiterSport(maintenant, zone)
    }

    // ── Boire ──────────────────────────────────────────────────────

    private suspend fun etatEau(maintenant: Instant, zone: TimeZone): EtatEau {
        val r = sante.reglages.value
        val local = maintenant.toLocalDateTime(zone)
        val debutDuJour = local.date.atStartOfDayIn(zone)
        val bu = sante.boissonsDepuis(debutDuJour).sumOf { it.ml }
        val moi = base.membres().monCompte()?.versDomaine()
        val age = Sante.ageLe(moi?.dateDeNaissance, local.date)
        val sport = Sante.jourDeSport(sante.tousLesRappels(), local.date.dayOfWeek.ordinal)
        val objectif = Sante.objectifDuJour(r, age, sport)
        val minute = local.hour * 60 + local.minute
        val dernier = sante.dernierRappelEau.takeIf { it > debutDuJour.toEpochMilliseconds() }?.let {
            Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).let { d -> d.hour * 60 + d.minute }
        }
        return EtatEau(bu, objectif, minute, dernier)
    }

    private data class EtatEau(val bu: Int, val objectif: Int, val minute: Int, val dernier: Int?)

    private suspend fun traiterEau(maintenant: Instant, zone: TimeZone) {
        val r = sante.reglages.value
        if (!r.rappelsEau) {
            annuler(ACTION_EAU)
            return
        }
        var e = etatEau(maintenant, zone)
        // Un verre bu depuis : la notification n'a plus lieu d'être.
        if (!Sante.enRetard(e.bu, e.objectif, e.minute, r.debut, r.fin)) {
            NotificationManagerCompat.from(contexte).cancel(TAG_EAU, ID)
        }
        val du = Sante.prochainRappelEau(e.bu, e.objectif, e.minute, r.debut, r.fin, r.ecart, e.dernier)
        if (du != null && du <= e.minute && Sante.enRetard(e.bu, e.objectif, e.minute, r.debut, r.fin)) {
            notifierEau(e, r.debut, r.fin)
            sante.dernierRappelEau = maintenant.toEpochMilliseconds()
            e = e.copy(dernier = e.minute)
        }
        val local = maintenant.toLocalDateTime(zone)
        val prochain = Sante.prochainRappelEau(e.bu, e.objectif, e.minute, r.debut, r.fin, r.ecart, e.dernier)
            ?.takeIf { it > e.minute }
            ?.let { minute(local.date.atTime(LocalTime(0, 0)), it, zone) }
            // Plus rien aujourd'hui : on recalcule au début de la journée de demain.
            ?: minute(local.date.plus(DatePeriod(days = 1)).atTime(LocalTime(0, 0)), r.debut + 1, zone)
        programmer(ACTION_EAU, prochain, exacte = false)
    }

    private fun minute(minuit: LocalDateTime, minute: Int, zone: TimeZone): Instant =
        minuit.toInstant(zone).plus(minute.toLong(), kotlinx.datetime.DateTimeUnit.MINUTE)

    private fun notifierEau(e: EtatEau, debut: Int, fin: Int) {
        val gestionnaire = NotificationManagerCompat.from(contexte)
        if (!gestionnaire.areNotificationsEnabled()) return
        val attendu = Sante.attenduA(e.objectif, e.minute, debut, fin)
        val heure = Sante.heureDeMinutes(e.minute / 60 * 60)
        val texte = "${Sante.litres(e.bu)} bu. Vers $heure, on en prévoyait ${Sante.litres((attendu + 25) / 50 * 50)}."
        val notification = NotificationCompat.Builder(contexte, CANAL_EAU)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Un verre d’eau ?")
            .setContentText(texte)
            .setContentIntent(ouvrir("boire"))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "+ 1 verre", action(ACTION_BOIRE).apply { putExtra(EXTRA_ML, Sante.VERRE_ML) }.enAttente(11))
            .addAction(0, "+ 50 cl", action(ACTION_BOIRE).apply { putExtra(EXTRA_ML, 500) }.enAttente(12))
            .addAction(0, "Plus tard", action(ACTION_PLUS_TARD).enAttente(13))
            .build()
        try {
            gestionnaire.notify(TAG_EAU, ID, notification)
        } catch (_: SecurityException) {
            // Autorisation retirée entre-temps.
        }
    }

    fun retirerEau() = NotificationManagerCompat.from(contexte).cancel(TAG_EAU, ID)

    // ── Sport ──────────────────────────────────────────────────────

    private suspend fun traiterSport(maintenant: Instant, zone: TimeZone) {
        val rappels = sante.tousLesRappels().filter { it.actif }
        val local = maintenant.toLocalDateTime(zone)
        val sautes = sante.sautes.filterValues { it >= local.date }
        val reports = sante.reports.filterKeys { id -> rappels.any { it.id == id } }.toMutableMap()
        // Le repère ne remonte pas plus d'une heure : un téléphone éteint ne rattrape pas toute une journée.
        val repere = Instant.fromEpochMilliseconds(
            maxOf(sante.sportTraiteJusqua.takeIf { it > 0 } ?: maintenant.toEpochMilliseconds(), maintenant.toEpochMilliseconds() - 3_600_000),
        )
        val depuis = repere.toLocalDateTime(zone)
        rappels.forEach { r ->
            val prevu = Sante.prochaineOccurrence(r, depuis, sautes[r.id])
            if (prevu != null && prevu.toInstant(zone) <= maintenant) notifierSport(r.id, r.nom)
        }
        reports.toMap().forEach { (id, quand) ->
            if (quand <= maintenant.toEpochMilliseconds()) {
                rappels.firstOrNull { it.id == id }?.let { notifierSport(it.id, it.nom) }
                reports.remove(id)
            }
        }
        sante.reports = reports
        sante.sautes = sautes
        sante.sportTraiteJusqua = maintenant.toEpochMilliseconds()

        val prochain = (
            rappels.mapNotNull { r -> Sante.prochaineOccurrence(r, local, sautes[r.id])?.toInstant(zone) } +
                reports.values.map { Instant.fromEpochMilliseconds(it) }
            ).minOrNull()
        if (prochain != null) programmer(ACTION_SPORT, prochain, exacte = true) else annuler(ACTION_SPORT)
    }

    private fun notifierSport(id: String, nom: String) {
        val gestionnaire = NotificationManagerCompat.from(contexte)
        if (!gestionnaire.areNotificationsEnabled()) return
        val code = id.hashCode()
        val notification = NotificationCompat.Builder(contexte, CANAL_SPORT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(nom)
            .setContentText("C’est l’heure de votre rappel de sport.")
            .setContentIntent(ouvrir("sport"))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "OK", action(ACTION_SPORT_OK).putExtra(EXTRA_RAPPEL, id).enAttente(code * 4 + 1))
            .addAction(0, "Dans 30 min", action(ACTION_SPORT_REPORTER).putExtra(EXTRA_RAPPEL, id).enAttente(code * 4 + 2))
            .addAction(0, "Pas aujourd’hui", action(ACTION_SPORT_SAUTER).putExtra(EXTRA_RAPPEL, id).enAttente(code * 4 + 3))
            .build()
        try {
            gestionnaire.notify(TAG_SPORT + id, ID, notification)
        } catch (_: SecurityException) {
            // Autorisation retirée entre-temps.
        }
    }

    fun retirerSport(id: String) = NotificationManagerCompat.from(contexte).cancel(TAG_SPORT + id, ID)

    suspend fun reporter(id: String) {
        sante.reports = sante.reports + (id to Clock.System.now().toEpochMilliseconds() + 30 * 60_000L)
        retirerSport(id)
        traiter()
    }

    suspend fun sauter(id: String) {
        val aujourdHui = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        sante.sautes = sante.sautes + (id to aujourdHui)
        sante.reports = sante.reports - id
        retirerSport(id)
        traiter()
    }

    // ── Android ────────────────────────────────────────────────────

    private fun creerLesCanaux() {
        val gestionnaire = contexte.getSystemService(NotificationManager::class.java)
        gestionnaire.createNotificationChannel(
            NotificationChannel(CANAL_EAU, "Boire", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Un rappel seulement en retard sur le rythme de la journée."
            },
        )
        gestionnaire.createNotificationChannel(
            NotificationChannel(CANAL_SPORT, "Rappels de sport", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Les rappels réglés dans Santé › Sport."
            },
        )
    }

    private fun ouvrir(onglet: String): PendingIntent = PendingIntent.getActivity(
        contexte, onglet.hashCode(),
        Intent(contexte, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_SANTE, onglet)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(nom: String): Intent =
        Intent(contexte, RecepteurSante::class.java).setAction(nom)

    private fun Intent.enAttente(code: Int): PendingIntent =
        PendingIntent.getBroadcast(contexte, code, this, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun alarme(action: String): PendingIntent = PendingIntent.getBroadcast(
        contexte, if (action == ACTION_EAU) 101 else 102,
        Intent(contexte, RecepteurSante::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun programmer(action: String, quand: Instant, exacte: Boolean) {
        val alarmes = contexte.getSystemService(AlarmManager::class.java)
        val peutEtreExacte = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmes.canScheduleExactAlarms()
        if (exacte && peutEtreExacte) {
            alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quand.toEpochMilliseconds(), alarme(action))
        } else {
            // Boire n'est pas à la minute près : Android peut regrouper l'alarme avec d'autres.
            alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quand.toEpochMilliseconds(), alarme(action))
        }
    }

    private fun annuler(action: String) {
        contexte.getSystemService(AlarmManager::class.java).cancel(alarme(action))
    }

    companion object {
        const val ACTION_EAU = "org.myhousehold.app.sante.EAU"
        const val ACTION_SPORT = "org.myhousehold.app.sante.SPORT"
        const val ACTION_BOIRE = "org.myhousehold.app.sante.BOIRE"
        const val ACTION_PLUS_TARD = "org.myhousehold.app.sante.PLUS_TARD"
        const val ACTION_SPORT_OK = "org.myhousehold.app.sante.SPORT_OK"
        const val ACTION_SPORT_REPORTER = "org.myhousehold.app.sante.SPORT_REPORTER"
        const val ACTION_SPORT_SAUTER = "org.myhousehold.app.sante.SPORT_SAUTER"
        const val EXTRA_ML = "ml"
        const val EXTRA_RAPPEL = "rappel"
        private const val CANAL_EAU = "sante-boire"
        private const val CANAL_SPORT = "sante-sport"
        private const val TAG_EAU = "sante:boire"
        private const val TAG_SPORT = "sante:sport:"
        private const val ID = 2
    }
}
