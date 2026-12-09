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

/** Les sept derniers jours : la barre pleine quand l'objectif est atteint, l'objectif en pointillés. */
@Composable
fun BarresDeLaSemaine(jours: List<JourDeBoisson>, modifier: Modifier = Modifier) {
    val e = eau()
    val gris = nuancier().gris
    val haut = (jours.maxOfOrNull { maxOf(it.ml, it.objectif) } ?: 1).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val pas = size.width / jours.size
            val largeur = pas * 0.6f
            jours.forEachIndexed { i, j ->
                val x = i * pas + (pas - largeur) / 2
                val h = size.height * j.ml / haut
                drawRoundRect(
                    if (j.atteint) e.plein else e.doux,
                    topLeft = Offset(x, size.height - h),
                    size = Size(largeur, h),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                val yObjectif = size.height - size.height * j.objectif / haut
                drawLine(
                    gris, Offset(x - 3.dp.toPx(), yObjectif), Offset(x + largeur + 3.dp.toPx(), yObjectif),
                    strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            jours.forEach { Text(it.lettre, style = MaterialTheme.typography.labelSmall, color = gris) }
        }
    }
}

/** Trois mois de pesées : les points, la moyenne sur quatre pesées, le poids visé en pointillés. */
@Composable
fun CourbeDuPoids(pesees: List<Pesee>, vise: Double?, maintenant: Instant, modifier: Modifier = Modifier) {
    val n = nuancier()
    val trois = 91L * 86_400_000L
    val debut = maintenant.toEpochMilliseconds() - trois
    val recentes = pesees.filter { it.quand.toEpochMilliseconds() >= debut }.sortedBy { it.quand }
    if (recentes.isEmpty()) return
    val lisse = Sante.moyenneGlissante(recentes)
    val valeurs = recentes.map { it.kg } + listOfNotNull(vise)
    val bas = kotlin.math.floor(valeurs.min() - 0.5)
    val hautBrut = kotlin.math.ceil(valeurs.max() + 0.5)
    val haut = if (hautBrut == bas) bas + 1 else hautBrut
    Canvas(modifier = modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = "Courbe du poids sur trois mois" }) {
        fun x(p: Pesee) = size.width * (p.quand.toEpochMilliseconds() - debut).toFloat() / trois
        fun y(v: Double) = (size.height * (1 - (v - bas) / (haut - bas))).toFloat()
        if (vise != null) {
            drawLine(
                n.gris, Offset(0f, y(vise)), Offset(size.width, y(vise)),
                strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            )
        }
        recentes.forEach { drawCircle(n.accent.copy(alpha = 0.35f), 3.5.dp.toPx(), Offset(x(it), y(it.kg))) }
        if (lisse.size > 1) {
            val chemin = Path()
            recentes.forEachIndexed { i, p -> if (i == 0) chemin.moveTo(x(p), y(lisse[i])) else chemin.lineTo(x(p), y(lisse[i])) }
            drawPath(chemin, n.accent, style = Stroke(width = 2.5.dp.toPx()))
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
