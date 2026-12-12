package org.myhousehold.app.agenda

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import androidx.core.content.ContextCompat
import org.myhousehold.core.RendezVous

/**
 * Un rendez-vous importé s'ouvre là d'où il vient, en grand :
 *
 * 1. dans l'agenda du téléphone, si un compte synchronisé (Google, DAVx⁵…)
 *    y a le même événement — retrouvé par son UID iCalendar ;
 * 2. sinon par sa page chez le fournisseur (Google Agenda l'intercepte
 *    s'il est installé, le navigateur sinon) ;
 * 3. sinon, rien : l'appelant montre la fiche de l'app.
 *
 * Renvoie vrai si une autre app a pris la main.
 */
fun ouvrirALOrigine(contexte: Context, rendezVous: RendezVous): Boolean {
    if (!rendezVous.importe) return false
    val evenement = rendezVous.uidOrigine?.let { evenementDuTelephone(contexte, it) }
    if (evenement != null) {
        val intention = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(Events.CONTENT_URI, evenement))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, rendezVous.debut.toEpochMilliseconds())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, rendezVous.fin.toEpochMilliseconds())
        if (lancer(contexte, intention)) return true
    }
    val lien = rendezVous.lienOrigine ?: return false
    return lancer(contexte, Intent(Intent.ACTION_VIEW, Uri.parse(lien)))
}

/** Ce que l'app saura ouvrir : pour dire « Ouvrir dans … » sur la fiche. */
fun peutOuvrirALOrigine(rendezVous: RendezVous): Boolean =
    rendezVous.importe && (rendezVous.uidOrigine != null || rendezVous.lienOrigine != null)

/**
 * L'événement de ce UID dans les agendas du téléphone, hors agenda de
 * l'app (qui recopie le foyer, et ne doit pas se renvoyer à lui-même).
 * Sans l'autorisation de lire l'agenda, on ne cherche pas.
 */
private fun evenementDuTelephone(contexte: Context, uid: String): Long? {
    val autorise = ContextCompat.checkSelfPermission(contexte, Manifest.permission.READ_CALENDAR) ==
        PackageManager.PERMISSION_GRANTED
    if (!autorise) return null
    return runCatching {
        contexte.contentResolver.query(
            Events.CONTENT_URI,
            arrayOf(Events._ID, Events.ACCOUNT_TYPE),
            "${Events.UID_2445} = ? AND ${Events.DELETED} = 0 AND ${Events.ORIGINAL_ID} IS NULL",
            arrayOf(uid),
            null,
        )?.use { c ->
            var trouve: Long? = null
            while (c.moveToNext() && trouve == null) {
                if (c.getString(1) != CalendarContract.ACCOUNT_TYPE_LOCAL) trouve = c.getLong(0)
            }
            trouve
        }
    }.getOrNull()
}

private fun lancer(contexte: Context, intention: Intent): Boolean = try {
    contexte.startActivity(intention.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
