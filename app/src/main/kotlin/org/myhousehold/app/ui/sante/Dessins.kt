package org.myhousehold.app.ui.sante

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Instant
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Pesee
import org.myhousehold.core.Sante

/** Le bleu de l'eau, qui distingue Boire du reste de l'app (le vert du foyer). */
data class Eau(val plein: Color, val doux: Color)

@Composable
fun eau(): Eau =
    if (nuancier().fond.luminance() < 0.5f) Eau(Color(0xFF38BDF8), Color(0xFF163648)) else Eau(Color(0xFF0284C7), Color(0xFFCFE8F6))

/** Ce qui a été bu sur l'objectif ; le trait marque ce qu'on prévoyait à cette heure-ci. */
@Composable
fun Jauge(bu: Int, objectif: Int, attendu: Int?, modifier: Modifier = Modifier) {
    val e = eau()
    val encre = nuancier().encre
    val part = if (objectif > 0) (bu.toFloat() / objectif).coerceIn(0f, 1f) else 0f
    val repere = attendu?.let { if (objectif > 0) (it.toFloat() / objectif).coerceIn(0f, 1f) else null }
    Canvas(
        modifier = modifier.fillMaxWidth().height(20.dp).semantics { contentDescription = "${(part * 100).toInt()} % de l’objectif" },
    ) {
        val h = 12.dp.toPx()
        val y = (size.height - h) / 2
        drawRoundRect(e.doux, topLeft = Offset(0f, y), size = Size(size.width, h), cornerRadius = CornerRadius(h / 2))
        if (part > 0f) drawRoundRect(e.plein, topLeft = Offset(0f, y), size = Size(size.width * part, h), cornerRadius = CornerRadius(h / 2))
        if (repere != null && repere > 0f && repere < 1f) {
            val x = size.width * repere
            drawLine(encre, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
        }
    }
}

data class JourDeBoisson(val lettre: String, val ml: Int, val objectif: Int) {
    val atteint: Boolean get() = ml >= objectif
}

/**
 * Les sept derniers jours : la barre pleine quand l'objectif est atteint,
 * l'objectif en pointillés, les litres à gauche, les jours en bas. Toucher
 * une barre montre ce qui a été bu ce jour-là.
 */
@Composable
fun BarresDeLaSemaine(jours: List<JourDeBoisson>, modifier: Modifier = Modifier) {
    val e = eau()
    val n = nuancier()
    val gris = n.gris
    val mesure = rememberTextMeasurer()
    val styleAxe = TextStyle(fontSize = 11.sp, color = gris)
    val styleBulle = TextStyle(fontSize = 12.sp, color = n.fond)
    val maxi = (jours.maxOfOrNull { maxOf(it.ml, it.objectif) } ?: 1).coerceAtLeast(1)
    // Une graduation tous les 0,5 L (ou 1 L au-delà de 3 L).
    val pas = if (maxi > 3000) 1000 else 500
    val haut = ((maxi + pas - 1) / pas) * pas
    var choisi by remember(jours) { mutableStateOf<Int?>(null) }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .semantics { contentDescription = "Ce qui a été bu les sept derniers jours, en litres" }
            .pointerInput(jours) {
                detectTapGestures { o ->
                    val gauche = 36.dp.toPx()
                    val i = ((o.x - gauche) / ((size.width - gauche) / jours.size)).toInt()
                    choisi = i.takeIf { it in jours.indices && it != choisi }
                }
            },
    ) {
        val gauche = 36.dp.toPx()
        val hautZone = 16.dp.toPx()
        val basZone = size.height - 18.dp.toPx()
        fun y(ml: Int) = basZone - (basZone - hautZone) * ml / haut
        drawText(mesure.measure("L", styleAxe), topLeft = Offset(0f, 0f))
        (0..haut step pas).forEach { v ->
            drawLine(n.trait, Offset(gauche, y(v)), Offset(size.width, y(v)), strokeWidth = 1f)
            val t = mesure.measure(Sante.litres(v).removeSuffix(" L"), styleAxe)
            drawText(t, topLeft = Offset(gauche - 6.dp.toPx() - t.size.width, y(v) - t.size.height / 2f))
        }
        val pasX = (size.width - gauche) / jours.size
        val largeur = pasX * 0.6f
        jours.forEachIndexed { i, j ->
            val x = gauche + i * pasX + (pasX - largeur) / 2
            val h = basZone - y(j.ml)
            drawRoundRect(
                if (j.atteint) e.plein else e.doux,
                topLeft = Offset(x, basZone - h),
                size = Size(largeur, h),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawLine(
                gris, Offset(x - 3.dp.toPx(), y(j.objectif)), Offset(x + largeur + 3.dp.toPx(), y(j.objectif)),
                strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            val t = mesure.measure(j.lettre, styleAxe)
            drawText(t, topLeft = Offset(x + largeur / 2 - t.size.width / 2f, basZone + 4.dp.toPx()))
        }
        choisi?.let { i ->
            val j = jours[i]
            val t = mesure.measure("${Sante.litres(j.ml)} sur ${Sante.litres(j.objectif)}", styleBulle)
            val marge = 6.dp.toPx()
            val l = t.size.width + 2 * marge
            val cx = gauche + i * pasX + pasX / 2
            val bx = (cx - l / 2).coerceIn(0f, size.width - l)
            val by = (y(j.ml) - t.size.height - marge - 8.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(n.encre, Offset(bx, by), Size(l, t.size.height + marge), CornerRadius(6.dp.toPx()))
            drawText(t, topLeft = Offset(bx + marge, by + marge / 2))
        }
    }
}

/** Les sept lettres des jours, celles choisies en couleur. */
@Composable
fun PastillesDesJours(jours: Int, modifier: Modifier = Modifier) {
    val n = nuancier()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Sante.LETTRES.forEachIndexed { i, l ->
            val oui = Sante.prevuCeJour(jours, i)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(if (oui) n.accentDoux else Color.Transparent, CircleShape)
                    .border(1.dp, if (oui) n.accent.copy(alpha = 0.5f) else n.trait, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(l, style = MaterialTheme.typography.labelSmall, color = if (oui) n.accentSombre else n.gris)
            }
        }
    }
}
