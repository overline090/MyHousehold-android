package org.myhousehold.app.ui.taches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.ui.commun.ApparenceDIcone
import org.myhousehold.app.ui.commun.ChoixDIcone
import org.myhousehold.app.ui.commun.PastilleGroupe
import org.myhousehold.app.ui.commun.SorteDIcone
import org.myhousehold.core.GroupeDeTaches

/** Les mêmes couleurs que sur l'interface web. */
val COULEURS_DE_GROUPE_DE_TACHES = listOf("#0F766E", "#65A30D", "#B45309", "#B91C1C", "#7C3AED", "#2563EB", "#DB2777", "#475569")

/**
 * Les groupes de tâches (Cuisine, Jardin, Voiture…) : les créer, les
 * renommer, changer leur icône, les ordonner, les supprimer. Supprimer
 * un groupe garde ses tâches, « Sans groupe ».
 */
@Composable
fun DialogueGroupesDeTaches(
    groupes: List<GroupeDeTaches>,
    tachesDuGroupe: (String) -> Int,
    onEnregistrer: (GroupeDeTaches) -> Unit,
    onSupprimer: (String) -> Unit,
    onDeplacer: (GroupeDeTaches, Int) -> Unit,
    onFermer: () -> Unit,
) {
    // null : rien d'ouvert ; un groupe d'id vide : un nouveau.
    var fiche by remember { mutableStateOf<GroupeDeTaches?>(null) }

    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text("Groupes de tâches") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Rangez les tâches par pièce ou par sujet : Cuisine, Jardin, Voiture… Chaque tâche choisit son groupe dans son formulaire.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                groupes.forEachIndexed { i, g ->
                    if (i > 0) HorizontalDivider()
                    val n = tachesDuGroupe(g.id)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PastilleGroupe(g, taille = 28.dp)
                        Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(g.nom, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (n > 1) "$n tâches" else "$n tâche",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeplacer(g, -1) }, enabled = i > 0) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Monter ${g.nom}")
                        }
                        IconButton(onClick = { onDeplacer(g, 1) }, enabled = i < groupes.lastIndex) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Descendre ${g.nom}")
                        }
                        IconButton(onClick = { fiche = g }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Modifier ${g.nom}")
                        }
                    }
                }
                if (groupes.isEmpty()) {
                    Text("Aucun groupe pour l’instant.", style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider()
                TextButton(onClick = { fiche = GroupeDeTaches(id = "", nom = "", couleur = COULEURS_DE_GROUPE_DE_TACHES.first(), position = groupes.size) }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Nouveau groupe", modifier = Modifier.padding(start = 6.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onFermer) { Text("Fermer") } },
    )

    fiche?.let { enCours ->
        FicheGroupeDeTaches(
            groupe = enCours.takeIf { it.id.isNotEmpty() },
            position = enCours.position,
            taches = if (enCours.id.isEmpty()) 0 else tachesDuGroupe(enCours.id),
            onEnregistrer = onEnregistrer,
            onSupprimer = onSupprimer,
            onFermer = { fiche = null },
        )
    }
}

/**
 * Créer ou modifier un groupe : son nom, son icône et sa couleur.
 * [groupe] null : un nouveau, rangé en [position].
 */
@Composable
fun FicheGroupeDeTaches(
    groupe: GroupeDeTaches?,
    position: Int,
    taches: Int,
    onEnregistrer: (GroupeDeTaches) -> Unit,
    onSupprimer: (String) -> Unit,
    onFermer: () -> Unit,
) {
    var nom by remember { mutableStateOf(groupe?.nom.orEmpty()) }
    var apparence by remember {
        mutableStateOf(
            if (groupe == null) {
                ApparenceDIcone(SorteDIcone.ICONE, "maison", couleur = COULEURS_DE_GROUPE_DE_TACHES.first())
            } else {
                ApparenceDIcone.lire(groupe.icone, groupe.couleur, null, "maison", COULEURS_DE_GROUPE_DE_TACHES.first())
            },
        )
    }
    var confirmer by remember { mutableStateOf(false) }
    val apercu = GroupeDeTaches(id = "", nom = nom, couleur = apparence.couleur, icone = apparence.iconeFinale)

    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text(if (groupe == null) "Nouveau groupe" else "Modifier le groupe") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PastilleGroupe(apercu, taille = 40.dp)
                    OutlinedTextField(
                        value = nom,
                        onValueChange = { nom = it.take(60) },
                        label = { Text("Nom") },
                        placeholder = { Text("Cuisine") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
                ChoixDIcone(apparence, COULEURS_DE_GROUPE_DE_TACHES, onChange = { apparence = it })
                if (groupe != null && confirmer) {
                    Text(
                        if (taches == 0) {
                            "Le groupe est vide : rien d’autre ne change."
                        } else {
                            "Ses $taches tâche${if (taches > 1) "s" else ""} restent, sans groupe."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = nom.isNotBlank() && apparence.valide,
                onClick = {
                    onEnregistrer(
                        GroupeDeTaches(
                            id = groupe?.id ?: DepotFoyer.nouvelId(),
                            nom = nom.trim(),
                            couleur = apparence.couleur,
                            position = groupe?.position ?: position,
                            icone = apparence.iconeFinale,
                        ),
                    )
                    onFermer()
                },
            ) { Text(if (groupe == null) "Créer" else "Enregistrer") }
        },
        dismissButton = {
            if (groupe != null) {
                TextButton(
                    onClick = {
                        if (confirmer) {
                            onSupprimer(groupe.id)
                            onFermer()
                        } else {
                            confirmer = true
                        }
                    },
                ) {
                    Text(if (confirmer) "Supprimer pour de bon" else "Supprimer", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onFermer) { Text("Annuler") }
            }
        },
    )
}
