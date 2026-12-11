package org.myhousehold.app.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Un choix parmi deux ou trois, aux libellés courts, en rangée segmentée.
 *
 * Sans la coche de Material, qui prend la place du libellé, et chaque
 * libellé sur une seule ligne : sur un écran étroit, ou avec une grande
 * taille de police, il se termine par « … » plutôt que de passer sur deux
 * lignes. Au-delà de trois choix, ou pour des libellés longs, c'est
 * [ChoixEnPuces].
 */
@Composable
fun <T> ChoixSegmente(
    options: List<Pair<T, String>>,
    choisi: T,
    onChoix: (T) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, (valeur, libelle) ->
            SegmentedButton(
                selected = valeur == choisi,
                onClick = { onChoix(valeur) },
                shape = formeSegment(index, options.size),
                enabled = enabled,
                icon = {},
            ) {
                Text(libelle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Un choix parmi plusieurs, en puces qui passent à la ligne : chaque
 * libellé garde sa largeur, quel que soit l'écran ou la taille de police.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoixEnPuces(
    options: List<Pair<T, String>>,
    choisi: T,
    onChoix: (T) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (valeur, libelle) ->
            val oui = valeur == choisi
            FilterChip(
                selected = oui,
                onClick = { onChoix(valeur) },
                label = { Text(libelle, maxLines = 1) },
                leadingIcon = if (oui) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
            )
        }
    }
}
