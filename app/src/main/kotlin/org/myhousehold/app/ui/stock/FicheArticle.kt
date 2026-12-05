package org.myhousehold.app.ui.stock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import org.myhousehold.app.conteneur
import org.myhousehold.app.ui.commun.Etiquette
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.commun.dansLaZone
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.enClairCourt
import org.myhousehold.app.ui.commun.enClairLong
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.FormeBouton
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.ArticleDeStock
import org.myhousehold.core.MouvementDeStock
import org.myhousehold.core.dessinerCode
import org.myhousehold.core.peremptionEnClair

/**
 * La fiche d'un article, à lire, comme le volet du site : le stock,
 * « Entrée… » et « Sortie… », la péremption, le code-barres, le lien pour
 * racheter, le détail et les entrées et sorties. Le crayon ouvre la fiche
 * à modifier ; la corbeille supprime, après confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranFicheArticle(modele: ModeleArticle, onFerme: () -> Unit, onModifier: () -> Unit, modifier: Modifier = Modifier) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val article by modele.article.collectAsStateWithLifecycle()
    val peutFaire by modele.peutFaire.collectAsStateWithLifecycle()
    val peutGerer by modele.peutGerer.collectAsStateWithLifecycle()
    val historique by modele.historique.collectAsStateWithLifecycle()
    var mouvement by remember { mutableStateOf<SensDuMouvement?>(null) }
    var confirmer by remember { mutableStateOf(false) }
    val n = nuancier()

    LaunchedEffect(etat.enregistre) {
        if (etat.enregistre) onFerme()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {},
            navigationIcon = {
                IconButton(onClick = onFerme) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            },
            actions = {
                if (peutGerer && article != null) {
                    IconButton(onClick = onModifier) { Icon(Icons.Outlined.Edit, contentDescription = "Modifier l’article") }
                    IconButton(onClick = { confirmer = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Supprimer l’article", tint = n.rouge)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = n.fond),
        )

        val a = article ?: return@Column
        val aujourdHui = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val tableau = etat.tableaux.firstOrNull { it.id == a.tableauId }
        val groupe = etat.groupes.firstOrNull { it.id == a.groupeId }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VignetteStock(a.icone, a.couleur, image = a.image, taille = 56)
                Column(modifier = Modifier.padding(start = 14.dp)) {
                    Text(a.nom, style = MaterialTheme.typography.headlineMedium)
                    val ou = listOfNotNull(tableau?.nom, groupe?.nom).joinToString(" · ")
                    if (ou.isNotEmpty()) Text(ou, style = MaterialTheme.typography.bodyMedium, color = n.gris)
                }
            }

            // Le stock, en grand ; le minimum à droite.
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .border(1.dp, n.trait, RoundedCornerShape(8.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Text(a.quantite.toString(), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = if (a.aRacheter) n.rouge else n.encre)
                Text("en stock", color = n.encreDouce, modifier = Modifier.padding(start = 12.dp, bottom = 5.dp).weight(1f))
                a.minimum?.let {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Minimum", style = MaterialTheme.typography.bodySmall, color = n.gris)
                        Text(it.toString(), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            if (peutFaire) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    Button(onClick = { mouvement = SensDuMouvement.ENTREE }, modifier = Modifier.weight(1f).height(44.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                        Text("Entrée…")
                    }
                    OutlinedButton(
                        onClick = { mouvement = SensDuMouvement.SORTIE },
                        enabled = a.quantite > 0,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = n.accent),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (a.quantite > 0) n.accent else n.trait),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                        Text("Sortie…")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            LigneDInfo("Péremption") {
                val p = a.peremption
                if (p == null) {
                    Text("—", color = n.gris)
                } else {
                    val clair = peremptionEnClair(p, aujourdHui)
                    val date = p.enClairLong()
                    if (clair.alerte) {
                        val rouge = a.perime(aujourdHui)
                        Etiquette(
                            "$date · ${clair.texte.replaceFirstChar { it.lowercase() }}",
                            if (rouge) n.rougeDoux else n.alerteFond,
                            if (rouge) n.rouge else n.alerte,
                        )
                    } else {
                        Text(date)
                    }
                }
            }
            a.codeBarres?.takeIf { it.isNotBlank() }?.let { code ->
                CodeBarres(code)
                HorizontalDivider(color = n.trait)
            }
            a.lien?.takeIf { it.isNotBlank() }?.let { lien ->
                val ouvrir = LocalUriHandler.current
                LigneDInfo("Racheter") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(role = Role.Button) { runCatching { ouvrir.openUri(lien) } },
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, tint = n.accent, modifier = Modifier.size(16.dp))
                        Text(
                            runCatching { android.net.Uri.parse(lien).host?.removePrefix("www.") }.getOrNull() ?: lien,
                            color = n.accent,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            TitreDeSection("Détail", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            val detail = a.detail?.takeIf { it.isNotBlank() }
            if (detail == null) {
                Text(
                    if (peutGerer) "Rien pour l’instant — le crayon pour en écrire un." else "Rien pour l’instant.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.gris,
                )
            } else {
                val trait = a.couleur?.let(::couleurDe) ?: n.accent
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(n.douce)
                        .drawBehind { drawRect(trait, size = size.copy(width = 3.dp.toPx())) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            TitreDeSection("Entrées et sorties", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            if (historique.isEmpty()) {
                Text("Aucune pour l’instant.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            }
            historique.forEach { m -> LigneDHistorique(m) }
        }
    }

    mouvement?.let { sens ->
        article?.let { a ->
            FeuilleMouvement(
                article = a,
                sens = sens,
                onDeclarer = { combien, raison -> modele.declarer(sens, combien, raison) },
                onFermer = { mouvement = null },
            )
        }
    }

    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Supprimer « ${article?.nom.orEmpty()} » ?") },
            text = { Text("L’article et ses entrées et sorties disparaissent du tableau.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    modele.supprimer()
                }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } },
        )
    }
}

/** Une ligne « libellé … valeur », un trait dessous. */
@Composable
private fun LigneDInfo(libelle: String, valeur: @Composable () -> Unit) {
    val n = nuancier()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    ) {
        Text(libelle, style = MaterialTheme.typography.bodyMedium, color = n.gris, modifier = Modifier.weight(1f))
        valeur()
    }
    HorizontalDivider(color = n.trait)
}

@Composable
private fun LigneDHistorique(m: MouvementDeStock) {
    val n = nuancier()
    val aujourdHui = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val moment = m.quand.dansLaZone()
    val ecart = moment.date.daysUntil(aujourdHui)
    val quand = when {
        ecart == 0 -> "aujourd’hui, ${moment.time.enClair()}"
        ecart in 1..6 -> moment.date.enClairCourt(aujourdHui)
        moment.date.year == aujourdHui.year -> moment.date.enClairLong().substringBeforeLast(' ')
        else -> moment.date.enClairLong()
    }
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(
            if (m.delta > 0) "+${m.delta}" else "−${-m.delta}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (m.delta < 0) n.rouge else n.accent,
            modifier = Modifier.width(34.dp),
        )
        Text(
            listOfNotNull(m.auteur ?: "Quelqu’un", quand, m.note?.takeIf { it.isNotBlank() }?.let { "« $it »" }).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = n.encreDouce,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/**
 * Le code-barres, en chiffres ou dessiné (EAN-13, UPC-A, EAN-8, Code 128).
 * Le choix se retient d'une fiche à l'autre ; un code qui ne se dessine
 * pas reste en chiffres.
 */
@Composable
private fun CodeBarres(code: String) {
    val n = nuancier()
    val preferences = LocalContext.current.conteneur.preferences
    val enImage by preferences.codeEnImage.collectAsStateWithLifecycle()
    val dessin = remember(code) { dessinerCode(code) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Code-barres", style = MaterialTheme.typography.bodyMedium, color = n.gris, modifier = Modifier.weight(1f))
            if (dessin != null) {
                Row(modifier = Modifier.clip(FormeBouton).border(1.dp, n.traitNet, FormeBouton)) {
                    Bascule(actif = !enImage, description = "En chiffres", onClick = { preferences.choisirCodeEnImage(false) }) {
                        Text("123", style = MaterialTheme.typography.bodySmall, fontWeight = if (!enImage) FontWeight.SemiBold else FontWeight.Normal)
                    }
                    Bascule(actif = enImage, description = "En barres", onClick = { preferences.choisirCodeEnImage(true) }) {
                        Icon(Icons.Outlined.ViewWeek, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        if (dessin != null && enImage) {
            val mesure = rememberTextMeasurer()
            val marge = if (dessin.ean) 11 else 4
            val largeur = dessin.modules.length + marge * 2
            val hauteur = if (dessin.ean) 62f else 58f
            Canvas(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = (largeur * 2.2f).coerceAtMost(280f).dp)
                    .fillMaxWidth()
                    .aspectRatio(largeur / hauteur)
                    .clip(RoundedCornerShape(4.dp))
                    .semantics { contentDescription = "${dessin.format} $code" },
            ) {
                val u = size.width / largeur
                drawRect(Color.White)
                dessin.barres.forEach { b ->
                    val h = when {
                        dessin.ean && !b.garde -> 46f
                        dessin.ean -> 52f
                        else -> 42f
                    }
                    drawRect(Color.Black, topLeft = Offset((b.x + marge) * u, 2 * u), size = Size(b.largeur * u, h * u))
                }
                val style = TextStyle(color = Color.Black, fontFamily = FontFamily.Monospace, fontSize = (10 * u).toSp())
                dessin.textes.forEach { (texte, x) ->
                    val t = mesure.measure(texte, style)
                    val base = (if (dessin.ean) 58f else 54f) * u
                    drawText(t, topLeft = Offset((x + marge) * u - t.size.width / 2f, base - t.firstBaseline))
                }
            }
        } else {
            Text(
                code,
                fontFamily = FontFamily.Monospace,
                fontSize = 18.sp,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Bascule(actif: Boolean, description: String, onClick: () -> Unit, contenu: @Composable () -> Unit) {
    val n = nuancier()
    androidx.compose.foundation.layout.Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(30.dp)
            .background(if (actif) n.accentDoux else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 10.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (actif) n.accentSombre else n.gris,
        ) { contenu() }
    }
}
