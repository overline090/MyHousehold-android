package org.myhousehold.app.ui.sante

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.CategorieImc
import org.myhousehold.core.Sante
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

// ── Les couleurs de l'IMC, les mêmes que sur le web ────────────────

/** Bleu, vert, ambre, rouge : plus sombres sur fond clair, plus vives sur fond sombre. */
@Composable
fun couleurImc(c: CategorieImc): Color {
    val sombre = nuancier().fond.luminance() < 0.5f
    return when (c) {
        CategorieImc.MAIGREUR -> if (sombre) Color(0xFF38BDF8) else Color(0xFF0284C7)
        CategorieImc.NORMALE -> if (sombre) Color(0xFF4ADE80) else Color(0xFF15803D)
        CategorieImc.SURPOIDS -> if (sombre) Color(0xFFFBBF24) else Color(0xFFD97706)
        CategorieImc.OBESITE -> if (sombre) Color(0xFFF87171) else Color(0xFFDC2626)
    }
}

@Composable
private fun couleursImc(): Map<CategorieImc, Color> = CategorieImc.entries.associateWith { couleurImc(it) }

/** « 25,5 » : un chiffre après la virgule, à la française. */
fun unChiffre(v: Double): String =
    String.format(Locale.FRANCE, "%.1f", v).removeSuffix(",0")

/** La corpulence en pastille de couleur : « Surpoids · IMC 25,5 ». */
@Composable
fun PastilleImc(imc: Double, modifier: Modifier = Modifier, avecValeur: Boolean = true) {
    val c = couleurImc(CategorieImc.de(imc))
    Row(
        modifier = modifier
            .background(c.copy(alpha = 0.14f), MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).background(c, CircleShape))
        Text(
            Sante.corpulenceEnClair(imc) + if (avecValeur) " · IMC ${unChiffre(imc)}" else "",
            style = MaterialTheme.typography.labelLarge,
            color = nuancier().encre,
        )
    }
}

// ── La réglette de l'IMC ───────────────────────────────────────────

private const val REGLETTE_BAS = 15.0
private const val REGLETTE_HAUT = 40.0

/**
 * Une réglette de l'IMC, de 15 à 40 : les quatre catégories en couleur, un
 * repère plein à la valeur, un repère creux au visé s'il y en a un.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegletteImc(valeur: Double?, modifier: Modifier = Modifier, vise: Double? = null) {
    val couleurs = couleursImc()
    val n = nuancier()
    val mesure = rememberTextMeasurer()
    val styleSeuil = TextStyle(fontSize = 11.sp, color = n.gris)
    val description = valeur?.let { "IMC ${unChiffre(it)} : ${Sante.corpulenceEnClair(it)}" } ?: "Catégories de l’IMC"
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = description }) {
            fun x(v: Double) = (size.width * ((v.coerceIn(REGLETTE_BAS, REGLETTE_HAUT) - REGLETTE_BAS) / (REGLETTE_HAUT - REGLETTE_BAS))).toFloat()
            val h = 10.dp.toPx()
            val y = 8.dp.toPx()
            CategorieImc.entries.forEachIndexed { i, c ->
                val x1 = x(maxOf(c.de, REGLETTE_BAS)) + if (i > 0) 1.dp.toPx() else 0f
                val x2 = x(minOf(c.a, REGLETTE_HAUT)) - if (i < 3) 1.dp.toPx() else 0f
                drawRoundRect(couleurs.getValue(c), Offset(x1, y), Size(x2 - x1, h), CornerRadius(if (i == 0 || i == 3) h / 2 else 0f))
            }
            listOf(18.5, 25.0, 30.0, 35.0).forEach { s ->
                val t = mesure.measure(unChiffre(s), styleSeuil)
                drawText(t, topLeft = Offset((x(s) - t.size.width / 2f).coerceIn(0f, size.width - t.size.width), y + h + 4.dp.toPx()))
            }
            vise?.let { v ->
                drawCircle(n.fond, 7.dp.toPx(), Offset(x(v), y + h / 2))
                drawCircle(n.encre, 7.dp.toPx(), Offset(x(v), y + h / 2), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
            }
            valeur?.let { v ->
                drawCircle(Color.Black.copy(alpha = 0.18f), 10.dp.toPx(), Offset(x(v), y + h / 2 + 1.dp.toPx()))
                drawCircle(n.fond, 9.dp.toPx(), Offset(x(v), y + h / 2))
                drawCircle(couleurs.getValue(CategorieImc.de(v)), 9.dp.toPx(), Offset(x(v), y + h / 2), style = Stroke(4.dp.toPx()))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CategorieImc.entries.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(9.dp).background(couleurs.getValue(c), CircleShape))
                    Text(c.libelle, style = MaterialTheme.typography.labelSmall, color = n.gris)
                }
            }
        }
    }
}

// ── Le graphique ───────────────────────────────────────────────────

data class PointG(val x: Long, val y: Double)

enum class Trace { POINTS, LIGNE, LES_DEUX }

data class SerieG(val libelle: String, val trace: Trace, val points: List<PointG>, val couleur: Color)

/** Une zone de couleur entre deux valeurs : le poids de forme, une catégorie d'IMC. */
data class BandeG(val de: Double, val a: Double, val couleur: Color)

/** Une ligne horizontale en pointillés : l'objectif. */
data class RepereG(val y: Double, val libelle: String)

private val MOIS_COURTS = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")

private fun dateCourte(ms: Long): String {
    val d = Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "${d.dayOfMonth} ${MOIS_COURTS[d.monthNumber - 1]}"
}

/** Un pas « rond » pour environ quatre graduations. */
private fun pasRond(etendue: Double): Double {
    val brut = etendue / 4
    val candidats = listOf(0.1, 0.2, 0.5, 1.0, 2.0, 2.5, 5.0, 10.0, 20.0, 25.0, 50.0, 100.0)
    return candidats.firstOrNull { it >= brut } ?: 100.0
}

/**
 * Une courbe annotée : les valeurs et l'unité à gauche, les dates en bas.
 * Toucher ou glisser montre la valeur du point le plus proche.
 */
@Composable
fun Graphique(
    series: List<SerieG>,
    debut: Long,
    fin: Long,
    unite: String,
    description: String,
    modifier: Modifier = Modifier,
    bornes: ClosedFloatingPointRange<Double>? = null,
    bandes: List<BandeG> = emptyList(),
    reperes: List<RepereG> = emptyList(),
    hauteur: Dp = 200.dp,
) {
    val n = nuancier()
    val mesure = rememberTextMeasurer()
    val styleAxe = TextStyle(fontSize = 11.sp, color = n.gris)
    val styleBulle = TextStyle(fontSize = 12.sp, color = n.fond)
    val tous = series.flatMap { it.points }
    if (tous.isEmpty()) return

    val (bas, haut) = bornes?.let { it.start to it.endInclusive } ?: run {
        val valeurs = tous.map { it.y } + reperes.map { it.y }
        val mini = valeurs.min()
        val maxi = valeurs.max()
        val marge = maxOf((maxi - mini) * 0.15, 0.5)
        val pas = pasRond(maxi - mini + 2 * marge)
        floor((mini - marge) / pas) * pas to ceil((maxi + marge) / pas) * pas
    }
    val pas = pasRond(haut - bas)
    val decimales = if (pas < 1) 1 else 0
    val graduations = generateSequence(ceil(bas / pas) * pas) { it + pas }.takeWhile { it <= haut + 1e-9 }.toList()
    val etendueX = (fin - debut).coerceAtLeast(1)

    var choisi by remember(series) { mutableStateOf<PointG?>(null) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(hauteur)
            .semantics { contentDescription = description }
            .pointerInput(series, debut, fin) {
                fun plusProche(o: Offset): PointG? {
                    val gauche = 40.dp.toPx()
                    val largeur = size.width - gauche - 8.dp.toPx()
                    val xMs = debut + ((o.x - gauche) / largeur * etendueX).toLong()
                    return tous.minByOrNull { abs(it.x - xMs) }
                }
                detectTapGestures { choisi = plusProche(it) }
            }
            .pointerInput(series, debut, fin) {
                fun plusProche(o: Offset): PointG? {
                    val gauche = 40.dp.toPx()
                    val largeur = size.width - gauche - 8.dp.toPx()
                    val xMs = debut + ((o.x - gauche) / largeur * etendueX).toLong()
                    return tous.minByOrNull { abs(it.x - xMs) }
                }
                // Horizontal seulement : glisser vers le haut fait toujours défiler l'écran.
                detectHorizontalDragGestures(onDragStart = { choisi = plusProche(it) }) { change, _ -> choisi = plusProche(change.position) }
            },
    ) {
        val gauche = 40.dp.toPx()
        val droite = size.width - 8.dp.toPx()
        val hautZone = 18.dp.toPx()
        val basZone = size.height - 20.dp.toPx()
        fun x(ms: Long) = gauche + (droite - gauche) * ((ms - debut).toFloat() / etendueX)
        fun y(v: Double) = (basZone - (basZone - hautZone) * ((v - bas) / (haut - bas))).toFloat()

        // L'unité, au-dessus de l'axe des valeurs.
        drawText(mesure.measure(unite, styleAxe), topLeft = Offset(0f, 0f))

        clipRect(gauche, hautZone, droite, basZone) {
            bandes.forEach { b ->
                val y1 = y(minOf(b.a, haut))
                val y2 = y(maxOf(b.de, bas))
                if (y2 > y1) drawRect(b.couleur.copy(alpha = 0.16f), Offset(gauche, y1), Size(droite - gauche, y2 - y1))
            }
        }
        graduations.forEach { v ->
            val yv = y(v)
            drawLine(n.trait, Offset(gauche, yv), Offset(droite, yv), strokeWidth = 1f)
            val t = mesure.measure(String.format(Locale.FRANCE, "%.${decimales}f", v), styleAxe)
            drawText(t, topLeft = Offset(gauche - 6.dp.toPx() - t.size.width, yv - t.size.height / 2f))
        }
        // Les dates : début, milieu, fin.
        listOf(debut, debut + etendueX / 2, fin).forEachIndexed { i, ms ->
            val t = mesure.measure(dateCourte(ms), styleAxe)
            val xt = when (i) {
                0 -> gauche
                2 -> droite - t.size.width
                else -> x(ms) - t.size.width / 2f
            }
            drawText(t, topLeft = Offset(xt, basZone + 4.dp.toPx()))
        }
        reperes.forEach { r ->
            val yr = y(r.y)
            drawLine(n.gris, Offset(gauche, yr), Offset(droite, yr), strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
            val t = mesure.measure(r.libelle, styleAxe)
            drawText(t, topLeft = Offset(droite - t.size.width, yr - t.size.height - 2.dp.toPx()))
        }
        clipRect(gauche - 6.dp.toPx(), hautZone - 6.dp.toPx(), droite + 6.dp.toPx(), basZone + 6.dp.toPx()) {
            series.forEach { s -> dessinerSerie(s, ::x, ::y) }
        }
        choisi?.let { p -> bulle(p, mesure, styleBulle, unite, n.encre, ::x, ::y, gauche, droite, hautZone, basZone) }
    }
}

private fun DrawScope.dessinerSerie(s: SerieG, x: (Long) -> Float, y: (Double) -> Float) {
    val tri = s.points.sortedBy { it.x }
    if (s.trace != Trace.POINTS && tri.size > 1) {
        val chemin = Path()
        tri.forEachIndexed { i, p -> if (i == 0) chemin.moveTo(x(p.x), y(p.y)) else chemin.lineTo(x(p.x), y(p.y)) }
        drawPath(chemin, s.couleur, style = Stroke(width = 2.5.dp.toPx()))
    }
    if (s.trace != Trace.LIGNE) {
        val alpha = if (s.trace == Trace.POINTS) 0.4f else 1f
        tri.forEach { drawCircle(s.couleur.copy(alpha = alpha), 3.5.dp.toPx(), Offset(x(it.x), y(it.y))) }
    }
}

/** La valeur du point touché, dans une bulle au-dessus de lui. */
private fun DrawScope.bulle(
    p: PointG,
    mesure: TextMeasurer,
    style: TextStyle,
    unite: String,
    encre: Color,
    x: (Long) -> Float,
    y: (Double) -> Float,
    gauche: Float,
    droite: Float,
    hautZone: Float,
    basZone: Float,
) {
    val px = x(p.x)
    val py = y(p.y)
    drawLine(encre.copy(alpha = 0.4f), Offset(px, hautZone), Offset(px, basZone), strokeWidth = 1.dp.toPx())
    drawCircle(encre, 5.dp.toPx(), Offset(px, py))
    val valeur = if (unite == "IMC") "IMC ${unChiffre(p.y)}" else "${unChiffre(p.y)} $unite"
    val t = mesure.measure("$valeur · ${dateCourte(p.x)}", style)
    val marge = 6.dp.toPx()
    val l = t.size.width + 2 * marge
    val h = t.size.height + marge
    val bx = (px - l / 2).coerceIn(gauche, droite - l)
    val by = (py - h - 10.dp.toPx()).let { if (it < 0f) py + 10.dp.toPx() else it }
    drawRoundRect(encre, Offset(bx, by), Size(l, h), CornerRadius(6.dp.toPx()))
    drawText(t, topLeft = Offset(bx + marge, by + marge / 2))
}
