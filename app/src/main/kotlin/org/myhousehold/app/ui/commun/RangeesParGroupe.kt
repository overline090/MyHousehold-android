package org.myhousehold.app.ui.commun

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.myhousehold.core.GroupeDeTaches
import org.myhousehold.core.rangerParGroupe

/** L'en-tête d'un groupe dans une liste rangée par groupe : pastille, nom, nombre. */
@Composable
fun TitreDeGroupe(groupe: GroupeDeTaches?, nombre: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(start = 4.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            if (groupe != null) {
                PastilleGroupe(groupe, taille = 18.dp)
            } else {
                Box(Modifier.size(9.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape))
            }
        }
        Text(
            groupe?.nom ?: "Sans groupe",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            nombre.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

/**
 * Des lignes de tâches, rangées par groupe si la préférence le demande :
 * chaque groupe sous son en-tête, dans l'ordre du foyer, sans groupe à la
 * fin. Sinon, telles quelles.
 */
fun <T> LazyListScope.rangeesParGroupe(
    elements: List<T>,
    parGroupe: Boolean,
    prefixe: String,
    cle: (T) -> String,
    groupeDe: (T) -> GroupeDeTaches?,
    /** Ce qui reste en tête, sans en-tête de groupe : les rendez-vous de l'agenda. */
    avant: (T) -> Boolean = { false },
    contenu: @Composable (T) -> Unit,
) {
    if (!parGroupe) {
        items(elements, key = cle) { contenu(it) }
        return
    }
    val (enTete, aRanger) = elements.partition(avant)
    items(enTete, key = cle) { contenu(it) }
    rangerParGroupe(aRanger, groupeDe).forEach { section ->
        item(key = "$prefixe-groupe-${section.groupe?.id ?: "aucun"}") {
            TitreDeGroupe(section.groupe, section.elements.size)
        }
        items(section.elements, key = cle) { contenu(it) }
    }
}
