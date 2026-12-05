package org.myhousehold.app.ui.commun

import android.graphics.BitmapFactory
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.myhousehold.app.ui.theme.FormeBouton
import org.myhousehold.app.ui.theme.nuancier
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.myhousehold.core.Membre
import org.myhousehold.core.Priorite

/**
 * L'en-tête d'un écran, comme sur le site : le titre en grand, ses
 * boutons carrés à droite, et un seul « + » plein, toujours le dernier.
 *
 * **Pas de sous-titre** — ni « 4 membres · Europe/Paris », ni « depuis
 * combien de temps ? ». Un sous-titre répète ce que le contenu montre
 * déjà et occupe la place de la première ligne utile.
 */
@Composable
fun EnTete(
    titre: String,
    modifier: Modifier = Modifier,
    vignette: (@Composable () -> Unit)? = null,
    onAjouter: (() -> Unit)? = null,
    descriptionAjout: String = "Ajouter",
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            vignette?.invoke()
            Text(
                text = titre,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions()
        if (onAjouter != null) {
            BoutonCarre(Icons.Filled.Add, descriptionAjout, onAjouter, ton = TonDeBouton.PLEIN)
        }
    }
}

/** Le ton d'un bouton carré : neutre, plein (l'action principale), entrée, ou danger. */
enum class TonDeBouton { NEUTRE, PLEIN, ACCENT, DANGER }

/**
 * Un bouton carré à icône seule, aux angles de 6 dp : les actions d'un
 * en-tête et les gestes d'une ligne. Son nom n'est que pour les
 * lecteurs d'écran.
 */
@Composable
fun BoutonCarre(
    icone: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ton: TonDeBouton = TonDeBouton.NEUTRE,
    enabled: Boolean = true,
    taille: Dp = 44.dp,
) {
    val n = nuancier()
    val (fond, bord, encre) = when (ton) {
        TonDeBouton.NEUTRE -> Triple(n.surface, n.traitNet, n.encreDouce)
        TonDeBouton.PLEIN -> Triple(n.accent, n.accent, n.accentEncre)
        TonDeBouton.ACCENT -> Triple(n.surface, n.accent, n.accent)
        TonDeBouton.DANGER -> Triple(n.rougeDoux, n.rougeTrait, n.rouge)
    }
    Box(
        modifier = modifier
            .size(taille)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(FormeBouton)
            .background(fond)
            .border(1.dp, bord, FormeBouton)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = null, tint = encre, modifier = Modifier.size(if (taille < 44.dp) 19.dp else 21.dp))
    }
}

/** Le titre d'une section, en petites capitales grises. */
@Composable
fun TitreDeSection(texte: String, modifier: Modifier = Modifier, compte: Int? = null) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = texte.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f),
        )
        if (compte != null) {
            Text(
                compte.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Le titre d'un groupe : une barre de sa couleur, son nom, combien il en a. */
@Composable
fun TitreDeGroupe(nom: String, couleur: Color, modifier: Modifier = Modifier, compte: Int? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
    ) {
        Box(Modifier.size(width = 4.dp, height = 17.dp).clip(RoundedCornerShape(2.dp)).background(couleur))
        Text(nom, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 9.dp))
        if (compte != null) {
            Text(
                compte.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 9.dp),
            )
        }
    }
}

/** Ce qu'une ligne dit d'un coup d'œil : rouge, il faut agir ; ambre, bientôt. */
enum class EtatDeLigne { ROUGE, AMBRE }

/**
 * Une ligne de liste, à plat : un trait dessous, et la couleur de son
 * état — un fond teinté et une barre de 3 dp à gauche. Pas de carte
 * arrondie : la liste se lit comme un tableau.
 */
@Composable
fun Rang(
    modifier: Modifier = Modifier,
    etat: EtatDeLigne? = null,
    onClick: (() -> Unit)? = null,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    val n = nuancier()
    val (fond, barre) = when (etat) {
        EtatDeLigne.ROUGE -> n.ligneRouge to n.rouge
        EtatDeLigne.AMBRE -> n.ligneAmbre to n.alerte
        null -> Color.Transparent to Color.Transparent
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(fond)
                .drawBehind { if (etat != null) drawRect(barre, size = size.copy(width = 3.dp.toPx())) }
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 10.dp, vertical = 11.dp),
            content = contenu,
        )
        HorizontalDivider(color = n.trait)
    }
}

@Composable
fun CarteFoyer(
    modifier: Modifier = Modifier,
    couleurBordure: Color = nuancier().trait,
    couleurFond: Color = MaterialTheme.colorScheme.surface,
    contenu: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = couleurFond),
        border = androidx.compose.foundation.BorderStroke(1.dp, couleurBordure),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) { contenu() }
    }
}

/**
 * L'étiquette d'une priorité. Une priorité **normale** n'en porte
 * aucune : si tout est étiqueté, plus rien ne ressort.
 */
@Composable
fun EtiquettePriorite(priorite: Priorite, modifier: Modifier = Modifier) {
    if (!priorite.meriteUneEtiquette) return

    val n = nuancier()
    val (fond, encre) = when (priorite) {
        Priorite.URGENTE -> n.rougeDoux to n.rouge
        Priorite.TRES_HAUTE, Priorite.HAUTE -> n.alerteFond to n.alerte
        else -> n.douce to n.encreDouce
    }

    Etiquette(texte = priorite.libelle, fond = fond, encre = encre, modifier = modifier)
}

@Composable
fun Etiquette(
    texte: String,
    fond: Color,
    encre: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(fond)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = texte, style = MaterialTheme.typography.labelSmall, color = encre)
    }
}

/** La pastille d'un membre : sa photo, ou ses initiales faute de photo. */
@Composable
fun Pastille(
    initiales: String,
    couleur: Color,
    modifier: Modifier = Modifier,
    taille: Int = 34,
    photo: String? = null,
) {
    val image = remember(photo) {
        photo?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
    }
    Box(
        modifier = modifier
            .size(taille.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(couleur),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initiales,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = (taille / 2.6).sp,
            )
        }
    }
}

/** La pastille d'un membre, photo comprise. */
@Composable
fun PastilleDe(membre: Membre, modifier: Modifier = Modifier, taille: Int = 34) =
    Pastille(membre.initiales, couleurDe(membre.couleur), modifier, taille, membre.photo)

/**
 * Ce qui s'affiche quand il n'y a rien : une phrase qui dit quoi faire
 * ensuite, jamais une page blanche.
 */
@Composable
fun EtatVide(
    titre: String,
    explication: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = titre,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = explication,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Marges communes au corps des écrans. */
val MargesDuCorps = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
