package org.myhousehold.app.ui.taches

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.myhousehold.app.donnees.FicheDeTache
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.dansLaZone
import org.myhousehold.app.ui.commun.enClairAbrege
import org.myhousehold.app.ui.commun.enClairJourMois
import org.myhousehold.app.ui.commun.enClairJournal
import org.myhousehold.app.ui.commun.initialeDuJour
import org.myhousehold.app.ui.commun.joursEnClair
import org.myhousehold.app.ui.commun.resteEnClair
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.EtatLongue
import org.myhousehold.core.Membre

/**
 * Une tâche longue ouverte : ce qui a été fait, ce qui reste, « Fait
 * aujourd'hui » avec une note, « Terminée… », les deux dernières semaines.
 */
@Composable
fun FicheLongue(f: FicheDeTache, moi: Membre?, aujourdHui: LocalDate, modele: ModeleFicheTache) {
    val ligne = f.affichee
    val etat = ligne.etatLongue
    val n = nuancier()
    var confirmer by remember { mutableStateOf(false) }

    // Les trois chiffres : travaillé, depuis quand, ce qui reste.
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chiffre("Travaillé", joursEnClair(ligne.joursTravailles.size), Modifier.weight(1f))
        Chiffre("Depuis le", ligne.joursTravailles.firstOrNull()?.enClairAbrege() ?: "—", Modifier.weight(1f))
        val restants = etat?.joursRestants
        when {
            etat?.etat == EtatLongue.TERMINEE ->
                Chiffre("Terminée le", ligne.tache.termineeLe?.dansLaZone()?.date?.enClairAbrege() ?: "—", Modifier.weight(1f))
            restants == null -> Chiffre("Date limite", "Aucune", Modifier.weight(1f))
            restants < 0 -> Chiffre("En retard", joursEnClair(-restants), Modifier.weight(1f), n.rouge)
            else -> Chiffre("Reste", resteEnClair(restants), Modifier.weight(1f), if (restants <= 7) n.alerte else null)
        }
    }

    when {
        etat?.etat == EtatLongue.PAS_COMMENCEE -> CarteFoyer(couleurFond = MaterialTheme.colorScheme.surfaceVariant) {
            Text(
                "Commence le ${ligne.tache.debutSerie?.enClairJourMois(aujourdHui).orEmpty()}. D’ici là, elle attend.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        etat?.etat == EtatLongue.TERMINEE -> {
            CarteFoyer(couleurFond = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "Terminée le ${ligne.tache.termineeLe?.dansLaZone()?.date?.enClairJourMois(aujourdHui).orEmpty()}, " +
                        "après ${joursEnClair(ligne.joursTravailles.size)} de travail.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            OutlinedButton(onClick = { modele.reprendre() }, modifier = Modifier.fillMaxWidth()) { Text("Reprendre") }
        }

        !ligne.tache.active -> Unit

        ligne.monJour == null -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { modele.faitAujourdHui(null) }, modifier = Modifier.weight(1.4f)) {
                Icon(Icons.Default.Check, contentDescription = null)
                Text("  Fait aujourd’hui")
            }
            OutlinedButton(onClick = { confirmer = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Terminée…")
            }
        }

        else -> {
            val mien = ligne.monJour
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(n.accentDoux, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "  Fait aujourd’hui${moi?.prenom?.let { " — $it" }.orEmpty()}",
                    style = MaterialTheme.typography.titleSmall,
                    color = n.accentSombre,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { modele.annulerMonJour() }) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Annuler")
                }
            }
            // La note s'enregistre d'elle-même, une seconde après la dernière frappe.
            var note by remember(mien.id) { mutableStateOf(mien.note.orEmpty()) }
            LaunchedEffect(note) {
                if (note == mien.note.orEmpty()) return@LaunchedEffect
                delay(1_000)
                modele.changerNote(mien.id, note)
            }
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 500) note = it },
                label = { Text("Ce qui a été fait (facultatif)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { confirmer = true }, modifier = Modifier.fillMaxWidth()) { Text("Terminée…") }
        }
    }

    TitreDeSection("Les deux dernières semaines")
    BandeDeJours(ligne.joursTravailles.toSet(), aujourdHui)

    if (confirmer) {
        val premier = ligne.joursTravailles.firstOrNull()
        val dernier = ligne.joursTravailles.lastOrNull()
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Terminer « ${ligne.tache.titre} » ?") },
            text = {
                Text(
                    buildString {
                        if (premier != null && dernier != null) {
                            append("${joursEnClair(ligne.joursTravailles.size)} de travail")
                            append(if (premier == dernier) ", le ${premier.enClairJourMois(aujourdHui)}. " else ", du ${premier.enClairJourMois(aujourdHui)} au ${dernier.enClairJourMois(aujourdHui)}. ")
                        }
                        append("Elle quitte la liste et rejoint « Terminées », avec son journal. On peut la reprendre.")
                    },
                )
            },
            confirmButton = {
                Button(onClick = { confirmer = false; modele.terminer() }) { Text("Terminée") }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun Chiffre(libelle: String, valeur: String, modifier: Modifier, couleur: androidx.compose.ui.graphics.Color? = null) {
    CarteFoyer(modifier = modifier) {
        Column {
            Text(libelle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                valeur,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = couleur ?: MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** Quatorze cases, la plus à droite aujourd'hui : pleine quand quelqu'un y a travaillé. */
@Composable
private fun BandeDeJours(travailles: Set<LocalDate>, aujourdHui: LocalDate) {
    val n = nuancier()
    val jours = (13 downTo 0).map { aujourdHui.minus(DatePeriod(days = it)) }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        jours.forEach { jour ->
            val plein = jour in travailles
            val estAujourdHui = jour == aujourdHui
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(if (plein) MaterialTheme.colorScheme.primary else n.douce, RoundedCornerShape(5.dp))
                        .border(
                            if (estAujourdHui) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, n.trait),
                            RoundedCornerShape(5.dp),
                        ),
                )
                Text(
                    jour.initialeDuJour(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (estAujourdHui) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (estAujourdHui) FontWeight.Bold else null,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** Le journal, jour par jour : qui y a travaillé, et ce qui a été fait. */
@Composable
fun JournalLongue(f: FicheDeTache, aujourdHui: LocalDate) {
    if (f.journal.isEmpty()) return
    val membres = f.affichee.membres
    val parJour = f.journal.groupBy { it.faiteLe!!.dansLaZone().date }
    TitreDeSection("Journal")
    Column {
        parJour.entries.forEachIndexed { index, (jour, saisies) ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val qui = saisies.mapNotNull { s -> s.faiteParId?.let { membres[it]?.prenom } }.distinct()
            val notes = saisies.mapNotNull { it.note?.takeIf { n -> n.isNotBlank() } }
            Row(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    jour.enClairJournal(aujourdHui),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(110.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when (qui.size) {
                            0 -> "—"
                            1 -> qui[0]
                            else -> qui.dropLast(1).joinToString(", ") + " et " + qui.last()
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    notes.forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
