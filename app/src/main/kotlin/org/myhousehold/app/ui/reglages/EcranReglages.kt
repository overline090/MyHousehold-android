package org.myhousehold.app.ui.reglages

import org.myhousehold.app.ui.theme.ChoixSegmente
import org.myhousehold.app.ui.theme.ChoixEnPuces
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.myhousehold.app.conteneur
import org.myhousehold.app.donnees.Apparence
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.PastilleDe
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.donnees.DepotSante
import org.myhousehold.app.donnees.DepotStock
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import org.myhousehold.core.enClair

@Composable
fun EcranReglages(
    modele: ModeleReglages,
    onOuvrirProfil: () -> Unit,
    onMiseAJour: () -> Unit,
    onRappels: () -> Unit,
    onAgendaTelephone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val apparence by modele.apparence.collectAsStateWithLifecycle()
    val miseAJour by LocalContext.current.conteneur.misesAJour.etat.collectAsStateWithLifecycle()
    var confirmationEffacement by remember { mutableStateOf(false) }
    val stock = LocalContext.current.conteneur.stock
    val portee = rememberCoroutineScope()
    val preferences = LocalContext.current.conteneur.preferences
    val rappelsActifs by preferences.rappelsActifs.collectAsStateWithLifecycle()
    val rappels by preferences.rappels.collectAsStateWithLifecycle()
    val joursAVenir by preferences.joursAVenir.collectAsStateWithLifecycle()
    val recurrentesAccueil by preferences.recurrentesAccueil.collectAsStateWithLifecycle()
    val tachesParGroupe by preferences.tachesParGroupe.collectAsStateWithLifecycle()
    val agendaTelephone by LocalContext.current.conteneur.agendaTelephone.etat.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        EnTete(titre = "Réglages")

        LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                CarteFoyer(modifier = Modifier.clickable(onClick = onOuvrirProfil)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        etat.moi?.let { moi ->
                            PastilleDe(moi, taille = 44)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(moi.nomComplet, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    moi.statut.nom,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "Modifier",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item { TitreDeSection("Apparence") }
            item {
                // « Automatique » est long : en puces, il garde sa place.
                ChoixEnPuces(APPARENCES, apparence, onChoix = modele::choisirApparence)
            }

            item { TitreDeSection("Rappels et accueil") }
            item {
                CarteFoyer(modifier = Modifier.clickable(onClick = onRappels)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Rappels de tâches", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            if (!rappelsActifs || rappels.isEmpty()) {
                                "Coupés"
                            } else {
                                rappels.joinToString(", ") { it.enClair().removeSuffix(" avant") } + " avant"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                CarteFoyer(modifier = Modifier.clickable { preferences.choisirRecurrentesAccueil(!recurrentesAccueil) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tâches récurrentes en retard et à venir", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Celles du jour sont toujours sur l’accueil. Masquées, celles des autres jours quittent « En retard » et « À venir », et restent dans Tâches.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = recurrentesAccueil, onCheckedChange = preferences::choisirRecurrentesAccueil)
                    }
                }
            }
            item {
                CarteFoyer(modifier = Modifier.clickable { preferences.choisirTachesParGroupe(!tachesParGroupe) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ranger les tâches par groupe", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Sur l’accueil et dans l’agenda, sous le nom de chaque groupe, dans l’ordre du foyer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = tachesParGroupe, onCheckedChange = preferences::choisirTachesParGroupe)
                    }
                }
            }
            item {
                // Jusqu'où l'accueil montre les tâches qui arrivent.
                Text(
                    "Tâches à venir sur l’accueil",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                ChoixSegmente(HORIZONS, joursAVenir, onChoix = preferences::choisirJoursAVenir)
            }

            item { TitreDeSection("Agenda") }
            item {
                CarteFoyer(modifier = Modifier.clickable(onClick = onAgendaTelephone)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Agenda du téléphone", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Les rendez-vous du foyer dans Google Agenda, Samsung, Outlook…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                !agendaTelephone.actif -> "Non lié"
                                agendaTelephone.erreur != null -> "Lié · pas à jour"
                                else -> "Lié · à jour"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (agendaTelephone.actif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { TitreDeSection("Application") }
            item {
                CarteFoyer(modifier = Modifier.clickable(onClick = onMiseAJour)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mise à jour", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            miseAJour.enClair(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (miseAJour.versionProposee != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            item { TitreDeSection("Plugins") }
            item {
                val actif = etat.foyer?.plugins?.contains(DepotStock.PLUGIN) == true
                val seul = etat.foyer?.local != false
                CarteFoyer {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gestion de stock", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (seul) {
                                    "Des tableaux d’articles : quantité, minimum, péremption. Ajoute « Stock » au menu."
                                } else {
                                    "Se choisit sur le serveur, dans Administration › Plugins."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = actif,
                            enabled = seul,
                            onCheckedChange = { oui -> portee.launch { stock.activer(DepotStock.PLUGIN, oui) } },
                        )
                    }
                }
            }

            item {
                val actif = etat.foyer?.plugins?.contains(DepotSante.PLUGIN) == true
                val seul = etat.foyer?.local != false
                CarteFoyer {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Santé", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (seul) {
                                    "Boire assez, suivre son poids, des rappels de sport. Tout reste privé. Ajoute « Santé » au menu."
                                } else {
                                    "Se choisit sur le serveur, dans Administration › Plugins."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = actif,
                            enabled = seul,
                            onCheckedChange = { oui -> portee.launch { stock.activer(DepotSante.PLUGIN, oui) } },
                        )
                    }
                }
            }

            if (etat.foyer?.plugins?.contains(DepotStock.PLUGIN) == true) {
                item {
                    val retirerEnScannant by preferences.retirerEnScannant.collectAsStateWithLifecycle()
                    CarteFoyer {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sortie en scannant", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Ajoute un bouton de scan au Stock : un code-barres ou un QR ouvre « Sortie » pour son article, " +
                                        "ou se lie à un article, ou en crée un.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = retirerEnScannant, onCheckedChange = preferences::choisirRetirerEnScannant)
                        }
                    }
                }
            }

            item { TitreDeSection("Ce foyer") }
            item {
                CarteFoyer {
                    Text(
                        "Effacer ce foyer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmationEffacement = true },
                    )
                    Text(
                        "Tâches, échéances et historique disparaissent de ce téléphone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                // Il n'y a pas de bouton pour retirer quelqu'un d'autre,
                // nulle part dans l'app : on ne sort pas quelqu'un d'un
                // foyer.
                Text(
                    "On ne retire personne d’autre du foyer : chacun supprime son propre compte.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmationEffacement) {
        AlertDialog(
            onDismissRequest = { confirmationEffacement = false },
            title = { Text("Effacer ce foyer ?") },
            text = {
                Text(
                    if (etat.foyer?.local == true) {
                        "Ce foyer n’existe que sur ce téléphone : rien ne pourra être récupéré."
                    } else {
                        "Ce téléphone oubliera ce foyer. Le serveur, lui, garde ses données."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmationEffacement = false
                    modele.effacerLeFoyer()
                }) {
                    Text("Effacer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmationEffacement = false }) { Text("Annuler") }
            },
        )
    }
}

private val HORIZONS = listOf(0 to "Non", 3 to "3 j", 7 to "7 j", 14 to "14 j", 30 to "30 j")

private val APPARENCES = listOf(
    Apparence.AUTOMATIQUE to "Automatique",
    Apparence.CLAIR to "Clair",
    Apparence.SOMBRE to "Sombre",
)
