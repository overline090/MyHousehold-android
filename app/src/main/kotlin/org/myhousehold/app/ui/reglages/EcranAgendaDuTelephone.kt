package org.myhousehold.app.ui.reglages

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.app.agenda.AgendaDuTelephone
import org.myhousehold.app.agenda.EchangeAgenda
import org.myhousehold.app.agenda.EtatAgendaDuTelephone
import org.myhousehold.app.conteneur
import org.myhousehold.app.ui.commun.BoutonCarre
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.enClairCourt
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.SorteDeNote
import org.myhousehold.core.Visibilite

/**
 * Réglages › Agenda du téléphone. Maquettes : `docs/mockups/agenda-telephone/`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAgendaDuTelephone(onFerme: () -> Unit, modifier: Modifier = Modifier) {
    val contexte = LocalContext.current
    val agenda = contexte.conteneur.agendaTelephone
    val etat by agenda.etat.collectAsStateWithLifecycle()
    val foyer by contexte.conteneur.depot.foyer.collectAsStateWithLifecycle(initialValue = null)
    val nomDuFoyer = foyer?.nom ?: "Mon foyer"
    val portee = rememberCoroutineScope()
    val n = nuancier()

    // L'accès se retire depuis les réglages d'Android : on le revérifie au retour.
    var verification by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        verification++
        if (agenda.etat.value.actif) portee.launch { agenda.synchroniser() }
    }
    val autorise = remember(verification) { agenda.autorise() }

    var explication by rememberSaveable { mutableStateOf(false) }
    var refuse by rememberSaveable { mutableStateOf(false) }
    var confirmationRetrait by rememberSaveable { mutableStateOf(false) }

    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { reponses ->
        verification++
        if (reponses.values.all { it }) {
            refuse = false
            portee.launch { agenda.lier() }
        } else {
            refuse = true
        }
    }

    fun lier() {
        if (agenda.autorise()) portee.launch { agenda.lier() } else explication = true
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Agenda du téléphone") },
            navigationIcon = {
                IconButton(onClick = onFerme) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = n.fond),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                (etat.actif || refuse) && !autorise -> Refus()
                etat.actif -> Lie(
                    etat = etat,
                    nomDuFoyer = nomDuFoyer,
                    onSynchroniser = { portee.launch { agenda.synchroniser() } },
                    onVisibilite = agenda::choisirVisibiliteParDefaut,
                )
                else -> Presentation(nomDuFoyer, etat.erreur)
            }
        }
        Column(modifier = Modifier.padding(16.dp)) {
            when {
                (etat.actif || refuse) && !autorise -> Button(
                    onClick = {
                        contexte.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexte.packageName, null)),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Ouvrir les réglages du téléphone") }
                etat.actif -> OutlinedButton(
                    onClick = { confirmationRetrait = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        containerColor = n.rougeDoux,
                        contentColor = n.rouge,
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, n.rougeTrait),
                ) { Text("Retirer l’agenda du téléphone") }
                else -> {
                    Button(onClick = ::lier, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lier l’agenda du téléphone")
                    }
                    Text(
                        "Se retire à tout moment : les rendez-vous du foyer, eux, ne bougent pas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = n.gris,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                }
            }
        }
    }

    if (explication) {
        ModalBottomSheet(
            onDismissRequest = { explication = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = n.surface,
        ) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 26.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Vignette(Icons.Outlined.CalendarMonth, n.accent)
                    Spacer(Modifier.width(12.dp))
                    Text("Android va vous demander l’accès à l’agenda", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Android ne sait pas donner l’accès à un seul agenda : il demande pour tous. " +
                        "MyHousehold, lui, ne s’occupe que du sien, « $nomDuFoyer ».",
                    style = MaterialTheme.typography.bodyLarge,
                    color = n.encreDouce,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    "Sans cet accès, rien ne change : le foyer garde son agenda dans l’app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.gris,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Row(modifier = Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { explication = false }, modifier = Modifier.weight(1f)) { Text("Annuler") }
                    Button(
                        onClick = {
                            explication = false
                            demande.launch(AgendaDuTelephone.PERMISSIONS)
                        },
                        modifier = Modifier.weight(1.5f),
                    ) { Text("Continuer") }
                }
            }
        }
    }

    if (confirmationRetrait) {
        AlertDialog(
            onDismissRequest = { confirmationRetrait = false },
            title = { Text("Retirer l’agenda du téléphone ?") },
            text = { Text("L’agenda « $nomDuFoyer » disparaît du téléphone. Les rendez-vous du foyer, eux, ne bougent pas.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmationRetrait = false
                    portee.launch { agenda.delier() }
                }) { Text("Retirer", color = n.rouge) }
            },
            dismissButton = { TextButton(onClick = { confirmationRetrait = false }) { Text("Annuler") } },
        )
    }
}

/**
 * « 12 rendez-vous supprimés sur le téléphone » : posée par-dessus
 * n'importe quel écran tant qu'on n'y a pas répondu.
 */
@Composable
fun QuestionDesSuppressions() {
    val contexte = LocalContext.current
    val agenda = contexte.conteneur.agendaTelephone
    val etat by agenda.etat.collectAsStateWithLifecycle()
    val foyer by contexte.conteneur.depot.foyer.collectAsStateWithLifecycle(initialValue = null)
    val portee = rememberCoroutineScope()
    val n = nuancier()
    val combien = etat.suppressionsEnAttente.size
    if (!etat.actif || combien == 0) return
    AlertDialog(
        onDismissRequest = {},
        title = { Text("$combien rendez-vous supprimés sur le téléphone") },
        text = {
            Column {
                Text(
                    "Ils ont disparu d’un coup de l’agenda « ${foyer?.nom ?: "du foyer"} ». Les supprimer aussi pour tout le foyer ?",
                )
                Text(
                    "Garder : ils reviennent sur le téléphone à la prochaine synchro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = n.gris,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { portee.launch { agenda.repondreAuxSuppressions(supprimer = true) } }) {
                Text("Supprimer du foyer", color = n.rouge)
            }
        },
        dismissButton = {
            TextButton(onClick = { portee.launch { agenda.repondreAuxSuppressions(supprimer = false) } }) {
                Text("Les garder")
            }
        },
    )
}

@Composable
private fun Presentation(nomDuFoyer: String, erreur: String?) {
    val n = nuancier()
    if (erreur != null) Bandeau(Icons.Outlined.WarningAmber, erreur)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Boite(Icons.Outlined.Home, n.accent, "Agenda du foyer")
        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = n.accent, modifier = Modifier.padding(horizontal = 14.dp).size(30.dp))
        Boite(Icons.Outlined.PhoneAndroid, Color(0xFF475569), "Agenda du téléphone")
    }
    listOf(
        "Un agenda « $nomDuFoyer » apparaît sur le téléphone" to
            "Dans l’app d’agenda que vous utilisez déjà : Google Agenda, Samsung, Outlook…",
        "Ce que vous y ajoutez ou changez revient au foyer" to
            "Un rendez-vous ajouté dans cet agenda-là est un rendez-vous du foyer, comme si vous l’aviez créé ici.",
        "Vos autres agendas ne sont pas touchés" to
            "MyHousehold ne lit et ne modifie que le sien. Rien ne part chez Google ni ailleurs.",
    ).forEachIndexed { i, (titre, texte) ->
        Row {
            Box(
                modifier = Modifier.size(26.dp).background(n.accentDoux, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", color = n.accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(titre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(texte, style = MaterialTheme.typography.bodyMedium, color = n.encreDouce)
            }
        }
    }
}

@Composable
private fun Lie(
    etat: EtatAgendaDuTelephone,
    nomDuFoyer: String,
    onSynchroniser: () -> Unit,
    onVisibilite: (Visibilite) -> Unit,
) {
    val n = nuancier()
    CarteFoyer {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val enErreur = etat.erreur != null
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background((if (enErreur) n.alerte else n.succes).copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(10.dp).background(if (enErreur) n.alerte else n.succes, CircleShape))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when {
                        etat.enCours -> "Synchronisation…"
                        enErreur -> "Pas à jour"
                        else -> "À jour"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    etat.erreur ?: listOfNotNull(
                        etat.derniereReussite?.let { depuis(it) },
                        "${etat.combien} rendez-vous dans « $nomDuFoyer »",
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = n.gris,
                )
            }
            BoutonCarre(Icons.Outlined.Refresh, "Synchroniser maintenant", onSynchroniser, enabled = !etat.enCours, taille = 40.dp)
        }
    }

    TitreDeSection("Ce que j’ajoute sur le téléphone", modifier = Modifier.padding(top = 6.dp))
    if (!etat.peutModifier) {
        Bandeau(
            Icons.Outlined.Lock,
            "Votre statut ne permet pas de créer ni de changer les rendez-vous : l’agenda du téléphone est en lecture seule.",
        )
    } else {
        Choix(
            actif = etat.visibiliteParDefaut == Visibilite.FOYER,
            titre = "Visible par le foyer",
            texte = "Sauf si vous le marquez « privé » dans l’agenda du téléphone.",
            onClick = { onVisibilite(Visibilite.FOYER) },
        )
        Choix(
            actif = etat.visibiliteParDefaut == Visibilite.PRIVE,
            titre = "Privé",
            texte = "Le foyer voit que vous êtes pris, pas pourquoi.",
            onClick = { onVisibilite(Visibilite.PRIVE) },
        )
    }

    TitreDeSection("Derniers échanges", modifier = Modifier.padding(top = 6.dp))
    if (etat.journal.isEmpty()) {
        Text("Rien pour l’instant.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
    }
    etat.journal.forEachIndexed { i, echange ->
        if (i > 0) HorizontalDivider(color = n.trait)
        LigneDuJournal(echange)
    }
}

@Composable
private fun LigneDuJournal(echange: EchangeAgenda) {
    val n = nuancier()
    val attention = echange.sorte == SorteDeNote.REMIS || echange.sorte == SorteDeNote.REPETE
    val icone = when (echange.sorte) {
        SorteDeNote.ENVOYE -> Icons.Outlined.ArrowUpward
        SorteDeNote.RECU -> Icons.Outlined.ArrowDownward
        SorteDeNote.REMIS -> Icons.Outlined.WarningAmber
        SorteDeNote.REPETE -> Icons.Outlined.Repeat
    }
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(if (attention) n.alerteFond else n.douce, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = if (attention) n.alerte else n.encreDouce, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(echange.texte, style = MaterialTheme.typography.bodyMedium)
            Text(momentEnClair(echange.quand), style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
    }
}

@Composable
private fun Refus() {
    Bandeau(
        Icons.Outlined.WarningAmber,
        "Android refuse l’accès à l’agenda. Il ne repose plus la question : l’accès se donne dans les réglages du téléphone, " +
            "rubrique Autorisations › Agenda.",
    )
}

@Composable
private fun Bandeau(icone: ImageVector, texte: String) {
    val n = nuancier()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(n.alerteFond, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(icone, contentDescription = null, tint = n.alerte, modifier = Modifier.size(18.dp).padding(top = 1.dp))
        Spacer(Modifier.width(10.dp))
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = n.alerteEncre)
    }
}

@Composable
private fun Choix(actif: Boolean, titre: String, texte: String, onClick: () -> Unit) {
    val n = nuancier()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(if (actif) 2.dp else 1.dp, if (actif) n.accent else n.trait, RoundedCornerShape(6.dp))
            .background(if (actif) n.accentDoux else n.surface, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = actif, onClick = onClick)
        Column(modifier = Modifier.padding(end = 8.dp)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(texte, style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
    }
}

@Composable
private fun Boite(icone: ImageVector, couleur: Color, libelle: String) {
    val n = nuancier()
    Column(
        modifier = Modifier
            .width(112.dp)
            .border(1.dp, n.trait, RoundedCornerShape(10.dp))
            .background(n.douce, RoundedCornerShape(10.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Vignette(icone, couleur)
        Spacer(Modifier.height(8.dp))
        Text(libelle, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Vignette(icone: ImageVector, couleur: Color) {
    Box(
        modifier = Modifier.size(44.dp).background(couleur, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

/** « Il y a 2 min », « il y a 3 h ». */
private fun depuis(quand: Long): String {
    val minutes = ((System.currentTimeMillis() - quand) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "À l’instant"
        minutes < 60 -> "Il y a $minutes min"
        minutes < 24 * 60 -> "Il y a ${minutes / 60} h"
        else -> momentEnClair(quand)
    }
}

/** « Aujourd’hui, 10 h 42 ». */
private fun momentEnClair(instant: Long): String {
    val moment = Instant.fromEpochMilliseconds(instant).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${moment.date.enClairCourt()}, ${moment.time.enClair()}"
}
