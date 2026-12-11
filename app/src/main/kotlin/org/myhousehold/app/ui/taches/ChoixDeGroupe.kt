package org.myhousehold.app.ui.taches

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.myhousehold.app.ui.commun.PastilleGroupe
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.core.GroupeDeTaches

private val HAUTEUR_DE_LIGNE = 48.dp

/**
 * Le groupe d'une tâche, en liste : pastille, nom, couleur, une coche sur
 * celui choisi. Au-delà de quatre lignes, elle défile ; elle s'ouvre sur
 * le groupe choisi.
 */
@Composable
fun ChoixDeGroupe(
    groupes: List<GroupeDeTaches>,
    choisi: String?,
    onChoix: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lignes: List<GroupeDeTaches?> = listOf(null) + groupes
    val etat = rememberLazyListState()
    LaunchedEffect(Unit) {
        val rang = lignes.indexOfFirst { it?.id == choisi }
        if (rang > 3) etat.scrollToItem(rang - 1)
    }
    val forme = RoundedCornerShape(8.dp)
    LazyColumn(
        state = etat,
        modifier = modifier
            .fillMaxWidth()
            // Quatre lignes et demie : la moitié qui dépasse dit qu'on peut défiler.
            .heightIn(max = HAUTEUR_DE_LIGNE * 4.5f)
            .clip(forme)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, forme),
    ) {
        itemsIndexed(lignes, key = { _, g -> g?.id ?: "sans-groupe" }) { rang, groupe ->
            if (rang > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LigneDeGroupe(groupe, selectionne = groupe?.id == choisi, onClick = { onChoix(groupe?.id) })
        }
    }
}

@Composable
private fun LigneDeGroupe(groupe: GroupeDeTaches?, selectionne: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HAUTEUR_DE_LIGNE)
            .background(if (selectionne) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
            .semantics { selected = selectionne }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (groupe != null) {
                PastilleGroupe(groupe, taille = 24.dp)
            } else {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        }
        Text(
            groupe?.nom ?: "Sans groupe",
            style = MaterialTheme.typography.bodyLarge,
            color = if (groupe == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (groupe != null) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(couleurDe(groupe.couleur)))
        }
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            if (selectionne) {
                Icon(Icons.Default.Check, contentDescription = "Choisi", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            } else {
                Spacer(Modifier.size(20.dp))
            }
        }
    }
}
