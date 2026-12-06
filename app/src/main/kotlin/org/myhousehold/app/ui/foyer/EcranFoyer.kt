package org.myhousehold.app.ui.foyer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.Clock
import org.myhousehold.app.ui.commun.BoutonCarre
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.PastilleDe
import org.myhousehold.app.ui.commun.Rang
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.TonDeBouton
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.FormeBouton
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Invitation
import org.myhousehold.core.StatutProposable
import org.myhousehold.core.codeDInvitationLisible
import org.myhousehold.core.expireDans

/**
 * Les membres et leur statut, et — pour qui gère les membres — le
 * « + » qui invite quelqu'un.
 *
 * Le statut dit ce que la personne peut faire. **Il se configure sur
 * l'interface web du serveur** : l'écran le dit, plutôt que de proposer
 * un réglage qui n'existe pas ici. On choisit seulement, parmi les
 * statuts du serveur, celui qu'aura la personne invitée.
 *
 * Il n'y a aucun bouton pour retirer quelqu'un du foyer — ni grisé, ni
 * caché derrière un appui long. La seule sortie est la suppression de
 * son propre compte.
 */
@Composable
fun EcranFoyer(
    modele: ModeleFoyer,
    onOuvrirInvitation: (String) -> Unit,
    onLierUnServeur: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val invitations by modele.invitations.collectAsStateWithLifecycle()
    val maximum = etat.contributions.values.maxOrNull() ?: 0
    var ajout by rememberSaveable { mutableStateOf(false) }
    var aAnnuler by remember { mutableStateOf<Invitation?>(null) }
    val n = nuancier()

    LaunchedEffect(etat.peutInviter) {
        if (etat.peutInviter) modele.rafraichir()
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Pas de sous-titre sous le nom du foyer : la liste en dessous
        // dit déjà combien de personnes le composent.
        EnTete(
            titre = etat.foyer?.nom ?: "Foyer",
            onAjouter = if (etat.peutAjouter) ({ ajout = true }) else null,
            descriptionAjout = "Ajouter quelqu’un au foyer",
        )

        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            item { TitreDeSection("Membres") }

            items(etat.membres, key = { it.id }) { membre ->
                Rang {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PastilleDe(membre, taille = 40)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(membre.nomComplet, style = MaterialTheme.typography.titleMedium)
                            Text(membre.statut.nom, style = MaterialTheme.typography.bodySmall, color = n.gris)
                        }
                    }
                }
            }

            if (etat.peutInviter && invitations.invitations.isNotEmpty()) {
                item {
                    TitreDeSection("Invitations en cours", modifier = Modifier.padding(top = 8.dp), compte = invitations.invitations.size)
                }
                items(invitations.invitations, key = { "invitation-" + it.id }) { invitation ->
                    LigneInvitation(
                        invitation = invitation,
                        onOuvrir = { onOuvrirInvitation(invitation.id) },
                        onAnnuler = { aAnnuler = invitation },
                    )
                }
            }

            if (etat.peutInviter && invitations.erreur != null && !ajout) {
                item {
                    Text(
                        invitations.erreur!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = n.alerteEncre,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .clip(FormeBouton)
                            .background(n.alerteFond)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            item {
                Text(
                    text = if (etat.foyer?.local == true) {
                        "Ce foyer est local à ce téléphone. Un serveur permettra de le " +
                            "partager, et c’est là que les statuts et leurs droits se " +
                            "configureront."
                    } else {
                        "Les statuts et leurs droits se configurent sur l’interface web du " +
                            "serveur."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.gris,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }

            if (etat.contributions.isNotEmpty()) {
                item { TitreDeSection("Contributions · 30 derniers jours", modifier = Modifier.padding(top = 8.dp)) }

                items(etat.membres, key = { "contribution-" + it.id }) { membre ->
                    val combien = etat.contributions[membre.id] ?: 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    ) {
                        Text(membre.prenom, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(72.dp))
                        LinearProgressIndicator(
                            progress = { if (maximum == 0) 0f else combien.toFloat() / maximum },
                            color = couleurDe(membre.couleur),
                            trackColor = n.trait,
                            modifier = Modifier.weight(1f),
                        )
                        Text("  $combien", style = MaterialTheme.typography.bodyMedium, color = n.gris)
                    }
                }
                item {
                    // Des faits, pas un palmarès.
                    Text(
                        "Un relevé, sans classement : des tâches faites, pas des points.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = n.gris,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }

    if (ajout) {
        if (etat.peutInviter) {
            FeuilleAjouter(
                modele = modele,
                onCree = { invitation ->
                    ajout = false
                    onOuvrirInvitation(invitation.id)
                },
                onFermer = {
                    ajout = false
                    modele.oublierErreur()
                },
            )
        } else {
            FeuilleSansServeur(
                onLier = {
                    ajout = false
                    onLierUnServeur()
                },
                onFermer = { ajout = false },
            )
        }
    }

    aAnnuler?.let { invitation ->
        AlertDialog(
            onDismissRequest = { aAnnuler = null },
            title = { Text("Annuler cette invitation ?") },
            text = { Text("Le code ${codeDInvitationLisible(invitation.code)} ne permettra plus de créer un compte.") },
            confirmButton = {
                TextButton(onClick = {
                    modele.annuler(invitation.id)
                    aAnnuler = null
                }) { Text("Annuler l’invitation", color = n.rouge) }
            },
            dismissButton = { TextButton(onClick = { aAnnuler = null }) { Text("Garder") } },
        )
    }
}

@Composable
private fun LigneInvitation(invitation: Invitation, onOuvrir: () -> Unit, onAnnuler: () -> Unit) {
    val n = nuancier()
    Rang(onClick = onOuvrir) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                Icons.Outlined.MailOutline,
                contentDescription = null,
                tint = n.accent,
                modifier = Modifier
                    .border(1.dp, n.accent, FormeBouton)
                    .padding(9.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    codeDInvitationLisible(invitation.code),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${invitation.statutNom} · ${expireDans(invitation.expireLe, Clock.System.now())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = n.gris,
                )
            }
            BoutonCarre(Icons.Outlined.QrCode2, "Afficher le QR code", onClick = onOuvrir, taille = 40.dp)
            BoutonCarre(Icons.Outlined.Delete, "Annuler l’invitation", onClick = onAnnuler, ton = TonDeBouton.DANGER, taille = 40.dp)
        }
    }
}

/** Choisir le statut de la personne invitée, puis créer le code. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeuilleAjouter(modele: ModeleFoyer, onCree: (Invitation) -> Unit, onFermer: () -> Unit) {
    val etat by modele.invitations.collectAsStateWithLifecycle()
    var choisi by rememberSaveable { mutableStateOf<String?>(null) }
    val n = nuancier()

    LaunchedEffect(Unit) { modele.chargerStatuts() }
    // Par défaut, le premier statut qui gère les tâches sans administrer : « Adulte » dans un foyer neuf.
    LaunchedEffect(etat.statuts) {
        if (choisi == null) choisi = statutParDefaut(etat.statuts)?.id
    }

    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = n.surface,
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Ajouter quelqu’un au foyer", style = MaterialTheme.typography.titleLarge)
            Text(
                "Un code à lui donner : la personne crée son compte avec, dans l’app, sur son téléphone.",
                style = MaterialTheme.typography.bodyMedium,
                color = n.gris,
            )
            Text(
                "Son statut",
                style = MaterialTheme.typography.bodyMedium,
                color = n.encreDouce,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
            )
            if (etat.statuts.isEmpty() && etat.enCours) {
                Text("Lecture des statuts du serveur…", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            }
            etat.statuts.forEach { statut ->
                val actif = statut.id == choisi
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(FormeBouton)
                        .background(if (actif) n.accentDoux else n.surface)
                        .border(if (actif) 2.dp else 1.dp, if (actif) n.accent else n.trait, FormeBouton)
                        .clickable(role = Role.RadioButton) { choisi = statut.id }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    RadioButton(selected = actif, onClick = { choisi = statut.id })
                    Column {
                        Text(statut.nom, style = MaterialTheme.typography.titleSmall)
                        Text(statut.resume, style = MaterialTheme.typography.bodySmall, color = n.gris)
                    }
                }
            }
            etat.erreur?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.alerteEncre,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(FormeBouton)
                        .background(n.alerteFond)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            Text(
                "Le code sert une fois, pendant 7 jours.",
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                OutlinedButton(onClick = onFermer, modifier = Modifier.weight(1f).height(48.dp)) { Text("Annuler") }
                Button(
                    onClick = { choisi?.let { modele.creer(it, onCree) } },
                    enabled = choisi != null && !etat.enCours,
                    modifier = Modifier.weight(1.4f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.MailOutline, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Créer le code")
                }
            }
        }
    }
}

/** « Adulte » dans un foyer neuf : on gère les tâches, sans administrer. */
internal fun statutParDefaut(statuts: List<StatutProposable>): StatutProposable? =
    statuts.firstOrNull {
        org.myhousehold.core.Droit.GERER_LES_TACHES in it.droits &&
            org.myhousehold.core.Droit.ADMINISTRER_LE_SERVEUR !in it.droits &&
            org.myhousehold.core.Droit.GERER_LES_STATUTS !in it.droits
    } ?: statuts.firstOrNull()

/** Un foyer local : pour ajouter quelqu'un, il faut un serveur. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeuilleSansServeur(onLier: () -> Unit, onFermer: () -> Unit) {
    val n = nuancier()
    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = n.surface,
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    Icons.Outlined.Dns,
                    contentDescription = null,
                    tint = n.accent,
                    modifier = Modifier.border(1.dp, n.accent, FormeBouton).padding(10.dp),
                )
                Text("Il faut un serveur", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "Ce foyer n’existe que sur ce téléphone. Pour y ajouter quelqu’un, il faut un serveur à la " +
                    "maison : chacun a alors son compte, sur son propre téléphone, et voit les mêmes tâches.",
                style = MaterialTheme.typography.bodyLarge,
                color = n.encreDouce,
            )
            Text(
                "Ce que vous avez déjà saisi part avec vous sur le serveur.",
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = onFermer, modifier = Modifier.weight(1f).height(48.dp)) { Text("Plus tard") }
                Button(onClick = onLier, modifier = Modifier.weight(1.4f).height(48.dp)) {
                    Icon(Icons.Outlined.Dns, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Lier un serveur")
                }
            }
        }
    }
}
