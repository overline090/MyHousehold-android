package org.myhousehold.app.agenda

import android.content.Context
import android.provider.CalendarContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.myhousehold.app.conteneur
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * L'agenda du téléphone, synchronisé même quand l'app est fermée : dès
 * qu'un agenda change sur le téléphone, et au moins tous les quarts
 * d'heure. S'il y a un serveur, ce qui vient du téléphone y part aussi,
 * et ce qui en vient arrive sur le téléphone.
 */
class TravailAgendaDuTelephone(contexte: Context, parametres: WorkerParameters) : CoroutineWorker(contexte, parametres) {
    override suspend fun doWork(): Result {
        val conteneur = applicationContext.conteneur
        val agenda = conteneur.agendaTelephone
        if (!agenda.etat.value.actif) return Result.success()
        agenda.synchroniser()
        if (conteneur.synchro.synchroniser()) agenda.synchroniser()
        // Un guet ne sert qu'une fois : le suivant prend le relais une fois celui-ci fini.
        if (GUET in tags) guetter(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        private const val REGULIER = "agenda-telephone-regulier"
        private const val GUET = "agenda-telephone-guet"

        fun planifier(contexte: Context) {
            val travaux = WorkManager.getInstance(contexte)
            travaux.enqueueUniquePeriodicWork(
                REGULIER,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<TravailAgendaDuTelephone>(15, TimeUnit.MINUTES).build(),
            )
            guetter(contexte, ExistingWorkPolicy.KEEP)
        }

        fun annuler(contexte: Context) {
            val travaux = WorkManager.getInstance(contexte)
            travaux.cancelUniqueWork(REGULIER)
            travaux.cancelUniqueWork(GUET)
        }

        /** Un travail qui attend un changement dans les agendas du téléphone. */
        private fun guetter(contexte: Context, politique: ExistingWorkPolicy) {
            val contraintes = Constraints.Builder()
                .addContentUriTrigger(CalendarContract.Events.CONTENT_URI, true)
                .setTriggerContentUpdateDelay(Duration.ofSeconds(5))
                .setTriggerContentMaxDelay(Duration.ofMinutes(1))
                .build()
            WorkManager.getInstance(contexte).enqueueUniqueWork(
                GUET,
                politique,
                OneTimeWorkRequestBuilder<TravailAgendaDuTelephone>().setConstraints(contraintes).addTag(GUET).build(),
            )
        }
    }
}
