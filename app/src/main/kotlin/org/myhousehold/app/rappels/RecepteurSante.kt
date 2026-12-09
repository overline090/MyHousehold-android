package org.myhousehold.app.rappels

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import org.myhousehold.app.conteneur

/**
 * Les alarmes du plugin Santé, et les boutons de ses notifications :
 * « + 1 verre », « + 50 cl », « Plus tard » ; « OK », « Dans 30 min »,
 * « Pas aujourd'hui ». Reçus de l'app elle-même seulement.
 */
class RecepteurSante : BroadcastReceiver() {
    override fun onReceive(contexte: Context, intent: Intent) {
        val conteneur = contexte.conteneur
        val rappels = conteneur.rappelsSante
        val fin = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val id = intent.getStringExtra(RappelsSante.EXTRA_RAPPEL)
                when (intent.action) {
                    RappelsSante.ACTION_BOIRE -> {
                        rappels.retirerEau()
                        conteneur.sante.boire(intent.getIntExtra(RappelsSante.EXTRA_ML, 250))
                    }
                    RappelsSante.ACTION_PLUS_TARD -> {
                        rappels.retirerEau()
                        conteneur.sante.dernierRappelEau = Clock.System.now().toEpochMilliseconds()
                    }
                    RappelsSante.ACTION_SPORT_OK -> id?.let { rappels.retirerSport(it) }
                    RappelsSante.ACTION_SPORT_REPORTER -> id?.let { rappels.reporter(it) }
                    RappelsSante.ACTION_SPORT_SAUTER -> id?.let { rappels.sauter(it) }
                }
                rappels.traiter()
            } finally {
                fin.finish()
            }
        }
    }
}
