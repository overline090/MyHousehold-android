package org.myhousehold.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.myhousehold.app.ui.commun.PastilleDe
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Foyer
import org.myhousehold.core.Membre

/**
 * Ce qui ne mérite pas un onglet vit dans le volet : on y va rarement,
 * mais on doit pouvoir y aller **depuis n'importe quel écran**.
 */
enum class EntreeDuVolet(
    val route: String,
    val libelle: String,
    val icone: ImageVector,
) {
    FOYER("foyer", "Foyer", Icons.Outlined.People),
    /** Plugin Gestion de stock : présent seulement s'il est activé. */
    STOCK("stock", "Stock", Icons.Outlined.Inventory2),
    /** Plugin Santé : présent seulement s'il est activé. */
    SANTE("sante", "Santé", Icons.Outlined.FavoriteBorder),
    PROFIL("profil", "Mon profil", Icons.Outlined.AccountCircle),
    SERVEUR("serveur", "Serveur", Icons.Outlined.Dns),
    REGLAGES("reglages", "Réglages", Icons.Outlined.Settings),
    A_PROPOS("a-propos", "À propos", Icons.Outlined.Info),
}

/**
 * Ouvre le volet. Fourni par l'écran hôte ; absent (null) là où il n'y a
 * pas de volet — à la première ouverture, par exemple.
 */
val LocalOuvrirVolet = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Le petit carré à la maison : la marque de l'app, dans la barre et le volet. */
@Composable
private fun Logo(taille: Int = 30) {
    val n = nuancier()
    Box(
        modifier = Modifier.size(taille.dp).clip(RoundedCornerShape(7.dp)).background(n.accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Home, contentDescription = null, tint = n.accentEncre, modifier = Modifier.size((taille * 0.6).dp))
    }
}

/**
 * La barre du haut des écrans principaux, du vert foncé de la colonne du
 * site : ☰, le foyer, et soi. Elle passe sous la barre d'état.
 */
@Composable
fun BarreDuFoyer(
    foyer: Foyer?,
    moi: Membre?,
    avecBarre: Boolean,
    onMenu: () -> Unit,
    onMoi: () -> Unit,
) {
    val n = nuancier()
    Column(modifier = Modifier.fillMaxWidth().background(n.rail).windowInsetsPadding(WindowInsets.statusBars)) {
        if (!avecBarre) return@Column
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.Menu, contentDescription = "Ouvrir le menu", tint = Color.White)
            }
            Logo()
            Text(
                foyer?.nom.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 10.dp),
            )
            if (moi != null) {
                Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClickLabel = "Mon profil", role = Role.Button, onClick = onMoi)) {
                    PastilleDe(moi, taille = 34)
                }
            }
        }
    }
}

/**
 * Les trois onglets du bas : clairs, l'actif en couleur d'accent avec un
 * trait au-dessus.
 */
@Composable
fun OngletsDuBas(estActif: (Destination) -> Boolean, onAller: (Destination) -> Unit) {
    val n = nuancier()
    Column(modifier = Modifier.fillMaxWidth().background(n.surface).windowInsetsPadding(WindowInsets.navigationBars)) {
        HorizontalDivider(color = n.trait)
        Row(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Destination.entries.forEach { d ->
                val actif = estActif(d)
                val couleur = if (actif) n.accent else n.gris
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .drawBehind {
                            if (actif) {
                                val l = size.width * 0.44f
                                drawRect(n.accent, topLeft = androidx.compose.ui.geometry.Offset((size.width - l) / 2, 0f), size = androidx.compose.ui.geometry.Size(l, 3.dp.toPx()))
                            }
                        }
                        .clickable(role = Role.Tab, onClick = { onAller(d) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(d.icone, contentDescription = null, tint = couleur, modifier = Modifier.size(24.dp))
                    Text(
                        d.libelle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal,
                        color = couleur,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}

/**
 * Le volet, du vert foncé de la colonne du site : le foyer en haut, les
 * rubriques, puis Réglages, À propos et son compte en bas.
 */
@Composable
fun ContenuDuVolet(
    moi: Membre?,
    foyer: Foyer?,
    routeActive: String?,
    onAllerOnglet: (Destination) -> Unit,
    onAller: (EntreeDuVolet) -> Unit,
) {
    val n = nuancier()
    ModalDrawerSheet(
        drawerContainerColor = n.rail,
        drawerContentColor = n.railEncre,
        drawerShape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
        modifier = Modifier.width(300.dp),
    ) {
        Column(modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp).padding(top = 18.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 18.dp)) {
                Logo(taille = 36)
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(foyer?.nom.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (foyer?.local != false) "Sans serveur" else "Lié au serveur",
                        style = MaterialTheme.typography.bodySmall,
                        color = n.railEncre,
                    )
                }
            }

            Destination.entries.forEach { d ->
                Lien(d.libelle, d.icone, actif = routeActive == d.route, onClick = { onAllerOnglet(d) })
            }
            listOf(EntreeDuVolet.FOYER, EntreeDuVolet.STOCK, EntreeDuVolet.SANTE, EntreeDuVolet.SERVEUR)
                .filter { it != EntreeDuVolet.STOCK || foyer?.plugins?.contains("stock") == true }
                .filter { it != EntreeDuVolet.SANTE || foyer?.plugins?.contains("sante") == true }
                .forEach { e -> Lien(e.libelle, e.icone, actif = routeActive == e.route, onClick = { onAller(e) }) }

            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp))
            listOf(EntreeDuVolet.REGLAGES, EntreeDuVolet.A_PROPOS).forEach { e ->
                Lien(e.libelle, e.icone, actif = routeActive == e.route, onClick = { onAller(e) })
            }

            if (moi != null) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(top = 6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClickLabel = "Mon profil") { onAller(EntreeDuVolet.PROFIL) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    PastilleDe(moi, taille = 40)
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(moi.nomComplet, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(moi.statut.nom, style = MaterialTheme.typography.bodySmall, color = n.railEncre)
                    }
                }
            }
        }
    }
}

@Composable
private fun Lien(libelle: String, icone: ImageVector, actif: Boolean, onClick: () -> Unit) {
    val n = nuancier()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (actif) n.railActif else Color.Transparent)
            .drawBehind { if (actif) drawRect(n.accent, size = size.copy(width = 3.dp.toPx())) }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(icone, contentDescription = null, tint = if (actif) Color.White else Color(0xFFD6E7E4), modifier = Modifier.size(22.dp))
        Text(
            libelle,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal,
            color = if (actif) Color.White else Color(0xFFD6E7E4),
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}
