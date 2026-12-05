package org.myhousehold.app.ui.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import org.myhousehold.app.ui.theme.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import org.myhousehold.app.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.myhousehold.app.ui.theme.FormeBouton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.ArticleDeStock

/** Ce qu'on déclare : quelque chose entre dans le stock, ou en sort. */
enum class SensDuMouvement { ENTREE, SORTIE }

/**
 * Une entrée ou une sortie : combien (au moins 1, et pour une sortie
 * jamais plus que le stock), et une raison facultative, gardée dans
 * l'historique de l'article. Pas de « + / − » qui change le stock en douce.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeuilleMouvement(
    article: ArticleDeStock,
    sens: SensDuMouvement,
    onDeclarer: (combien: Int, raison: String) -> Unit,
    onFermer: () -> Unit,
) {
    val entree = sens == SensDuMouvement.ENTREE
    var texte by rememberSaveable { mutableStateOf("1") }
    var raison by rememberSaveable { mutableStateOf("") }
    val plafond = if (entree) 99_999 else article.quantite
    val combien = texte.toIntOrNull()
    val valide = combien != null && combien in 1..plafond
    val apres = if (entree) article.quantite + (combien ?: 0) else (article.quantite - (combien ?: 0)).coerceAtLeast(0)
    val passeSousLeMinimum = !entree && article.minimum != null && !article.aRacheter && apres < article.minimum!!

    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = nuancier().surface,
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VignetteStock(article.icone, article.couleur, image = article.image, taille = 44)
                Text(
                    "${if (entree) "Entrée" else "Sortie"} — ${article.nom}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).padding(start = 14.dp),
                )
            }

            if (!entree && article.quantite == 0) {
                Text("Il n’en reste plus : rien à sortir.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quantité", style = MaterialTheme.typography.bodyMedium, color = nuancier().encreDouce)
                    ChampQuantite(texte = texte, onTexte = { texte = it }, plafond = plafond, nom = article.nom)
                    Text(
                        buildString {
                            append("${article.quantite} en stock, $apres après ${if (entree) "l’entrée" else "la sortie"}")
                            if (!entree && combien != null && combien > plafond) append(" — il n’y en a que ${article.quantite}")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = raison,
                    onValueChange = { raison = it.take(300) },
                    label = { Text("Raison (facultatif)") },
                    placeholder = { Text(if (entree) "Courses du samedi" else "Pour qui, pourquoi") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (passeSousLeMinimum) {
                    Text(
                        "Passera sous le minimum : l’article rejoint « À racheter ».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = nuancier().alerteEncre,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(FormeBouton)
                            .background(nuancier().alerteFond)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onFermer, modifier = Modifier.weight(1f).height(48.dp)) { Text("Annuler") }
                Button(
                    onClick = {
                        combien?.let { onDeclarer(it, raison) }
                        onFermer()
                    },
                    enabled = valide,
                    modifier = Modifier.weight(1.4f).height(48.dp),
                ) {
                    Icon(
                        if (entree) Icons.AutoMirrored.Outlined.Login else Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(if (entree) "Déclarer l’entrée" else "Déclarer la sortie")
                }
            }
        }
    }
}

/**
 * Une quantité qu'on tape, avec « − » et « + » dans le champ pour aller
 * plus vite : au moins 1, au plus `plafond`.
 */
@Composable
fun ChampQuantite(texte: String, onTexte: (String) -> Unit, plafond: Int, nom: String, modifier: Modifier = Modifier) {
    val n = nuancier()
    val nombre = texte.toIntOrNull()
    val faux = nombre == null || nombre !in 1..plafond
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(52.dp)
            .clip(FormeBouton)
            .border(if (faux) 2.dp else 1.dp, if (faux) n.rouge else n.traitNet, FormeBouton),
    ) {
        Pas(Icons.Outlined.Remove, "Un de moins : $nom", enabled = (nombre ?: 0) > 1) {
            onTexte(((nombre ?: 2) - 1).coerceIn(1, plafond.coerceAtLeast(1)).toString())
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(n.trait))
        BasicTextField(
            value = texte,
            onValueChange = { v -> onTexte(v.filter(Char::isDigit).take(5)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.titleLarge.copy(color = n.encre, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(n.accent),
            modifier = Modifier.width(88.dp).semantics { contentDescription = "Quantité : $nom" },
        )
        Box(Modifier.width(1.dp).fillMaxHeight().background(n.trait))
        Pas(Icons.Outlined.Add, "Un de plus : $nom", enabled = (nombre ?: 0) < plafond) {
            onTexte(((nombre ?: 0) + 1).coerceIn(1, plafond.coerceAtLeast(1)).toString())
        }
    }
}

@Composable
private fun Pas(icone: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val n = nuancier()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Icon(icone, contentDescription = null, tint = if (enabled) n.encreDouce else n.traitNet)
    }
}
