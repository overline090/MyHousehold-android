package org.myhousehold.app.ui.sante

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.app.conteneur
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Sante

/**
 * Les tuiles Santé de l'accueil, quand le plugin est activé : où on en est
 * de boire (deux boutons pour noter sans ouvrir l'écran), et le sport du jour.
 */
@Composable
fun TuilesSante(onOuvrir: () -> Unit, modifier: Modifier = Modifier) {
    val conteneur = LocalContext.current.conteneur
    val sante = conteneur.sante
    val actif by sante.actif.collectAsStateWithLifecycle(initialValue = false)
    if (!actif) return
    val reglages by sante.reglages.collectAsStateWithLifecycle()
    val boissonsFlux = remember(sante) { sante.boissons() }
    val boissons by boissonsFlux.collectAsStateWithLifecycle(initialValue = emptyList())
    val rappels by sante.rappels.collectAsStateWithLifecycle(initialValue = emptyList())
    val moi by conteneur.depot.moi.collectAsStateWithLifecycle(initialValue = null)
    val portee = rememberCoroutineScope()
    val n = nuancier()

    val zone = TimeZone.currentSystemDefault()
    val maintenant = Clock.System.now().toLocalDateTime(zone)
    val jour = maintenant.date
    val age = Sante.ageLe(moi?.dateDeNaissance, jour)
    val objectif = Sante.objectifDuJour(reglages, age, Sante.jourDeSport(rappels, jour.dayOfWeek.ordinal))
    val bu = boissons.filter { dateDe(it.quand, zone) == jour }.sumOf { it.ml }
    val minute = maintenant.hour * 60 + maintenant.minute
    val attendu = if (minute in reglages.debut..reglages.fin) Sante.attenduA(objectif, minute, reglages.debut, reglages.fin) else null
    val retard = Sante.enRetard(bu, objectif, minute, reglages.debut, reglages.fin)

    Column(modifier = modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CarteFoyer(modifier = Modifier.clickable(onClickLabel = "Ouvrir Santé", onClick = onOuvrir)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Boire", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    when {
                        bu >= objectif -> "objectif atteint"
                        retard -> "un peu en retard"
                        else -> "dans le rythme"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (retard) n.alerteEncre else n.gris,
                )
            }
            Text("${Sante.litres(bu)} sur ${Sante.litres(objectif)} aujourd’hui", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Jauge(bu, objectif, attendu)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { portee.launch { sante.boire(250) } }, modifier = Modifier.weight(1f)) { Text("+ 1 verre · 25 cl") }
                OutlinedButton(onClick = { portee.launch { sante.boire(500) } }, modifier = Modifier.weight(1f)) { Text("+ 50 cl") }
            }
        }
        val duJour = rappels.filter { it.actif && it.prevu(jour.dayOfWeek.ordinal) }
        if (duJour.isNotEmpty()) {
            CarteFoyer(modifier = Modifier.clickable(onClickLabel = "Ouvrir Santé", onClick = onOuvrir)) {
                Text("Sport aujourd’hui", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                duJour.forEach { r ->
                    Text("${r.nom} · Rappel à ${r.heure(jour.dayOfWeek.ordinal)}", style = MaterialTheme.typography.bodyMedium, color = n.encreDouce)
                }
            }
        }
    }
}
