package org.myhousehold.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Le style C6, le même que le site : les jetons des maquettes validées
 * (`docs/mockups/c6`). Les couleurs vivent ici et nulle part ailleurs —
 * une valeur écrite en dur dans un écran finit toujours par diverger de
 * son thème sombre.
 */
@Immutable
data class Nuancier(
    val fond: Color,
    val surface: Color,
    val douce: Color,
    val encre: Color,
    val encreDouce: Color,
    val gris: Color,
    val trait: Color,
    val traitNet: Color,
    val accent: Color,
    val accentSombre: Color,
    val accentDoux: Color,
    val accentEncre: Color,
    val alerte: Color,
    val alerteFond: Color,
    val alerteEncre: Color,
    val rouge: Color,
    val rougeDoux: Color,
    val rougeTrait: Color,
    val rougeEncre: Color,
    /** Le fond d'une ligne qui demande d'agir : en retard, à racheter… */
    val ligneRouge: Color,
    /** …ou bientôt : bientôt périmé, à faire bientôt. */
    val ligneAmbre: Color,
    val succes: Color,
    /** La barre du haut et le volet : le vert foncé de la colonne du site. */
    val rail: Color,
    val railActif: Color,
    val railEncre: Color,
)

val NuancierClair = Nuancier(
    fond = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    douce = Color(0xFFF6FAF9),
    encre = Color(0xFF0D1211),
    encreDouce = Color(0xFF33403C),
    gris = Color(0xFF6B7773),
    trait = Color(0xFFE3E7E6),
    traitNet = Color(0xFFD3D9D7),
    accent = Color(0xFF0F766E),
    accentSombre = Color(0xFF115E59),
    accentDoux = Color(0xFFE3F3F0),
    accentEncre = Color(0xFFFFFFFF),
    alerte = Color(0xFFB45309),
    alerteFond = Color(0xFFFDF0E1),
    alerteEncre = Color(0xFF6B3C09),
    rouge = Color(0xFFDC2626),
    rougeDoux = Color(0xFFFDECEC),
    rougeTrait = Color(0xFFF5C2C2),
    rougeEncre = Color(0xFFFFFFFF),
    ligneRouge = Color(0xFFFDF1F1),
    ligneAmbre = Color(0xFFFDF6EA),
    succes = Color(0xFF15803D),
    rail = Color(0xFF0F3D39),
    railActif = Color(0xFF1F5D56),
    railEncre = Color(0xFF9FC9C3),
)

// Thème sombre : un écran de cuisine la nuit, et un téléphone qu'on
// consulte au lit.
val NuancierSombre = Nuancier(
    fond = Color(0xFF121816),
    surface = Color(0xFF18211F),
    douce = Color(0xFF1D2725),
    encre = Color(0xFFE8EFED),
    encreDouce = Color(0xFFC3D0CC),
    gris = Color(0xFF9BADA8),
    trait = Color(0xFF2A3633),
    traitNet = Color(0xFF3A4744),
    accent = Color(0xFF2DD4BF),
    accentSombre = Color(0xFF5EEAD4),
    accentDoux = Color(0xFF16302C),
    accentEncre = Color(0xFF06201D),
    alerte = Color(0xFFF5A524),
    alerteFond = Color(0xFF2E2210),
    alerteEncre = Color(0xFFF6C97A),
    rouge = Color(0xFFF87171),
    rougeDoux = Color(0xFF341818),
    rougeTrait = Color(0xFF5B2626),
    rougeEncre = Color(0xFF2A0808),
    ligneRouge = Color(0xFF2A1A1A),
    ligneAmbre = Color(0xFF2A2214),
    succes = Color(0xFF4ADE80),
    rail = Color(0xFF0A0E0D),
    railActif = Color(0xFF16302C),
    railEncre = Color(0xFF8FB3AD),
)

private fun palette(n: Nuancier, sombre: Boolean) = if (sombre) {
    darkColorScheme(
        primary = n.accent, onPrimary = n.accentEncre,
        primaryContainer = n.accentDoux, onPrimaryContainer = n.accentSombre,
        secondary = n.encreDouce, onSecondary = n.surface,
        secondaryContainer = n.accentDoux, onSecondaryContainer = n.accentSombre,
        background = n.fond, onBackground = n.encre,
        surface = n.surface, onSurface = n.encre,
        surfaceVariant = n.douce, onSurfaceVariant = n.gris,
        surfaceTint = n.surface,
        surfaceContainerLowest = n.fond, surfaceContainerLow = n.surface, surfaceContainer = n.surface,
        surfaceContainerHigh = n.douce, surfaceContainerHighest = n.douce,
        outline = n.traitNet, outlineVariant = n.trait,
        error = n.rouge, onError = n.rougeEncre,
        errorContainer = n.rougeDoux, onErrorContainer = n.rouge,
    )
} else {
    lightColorScheme(
        primary = n.accent, onPrimary = n.accentEncre,
        primaryContainer = n.accentDoux, onPrimaryContainer = n.accentSombre,
        secondary = n.encreDouce, onSecondary = n.surface,
        secondaryContainer = n.accentDoux, onSecondaryContainer = n.accentSombre,
        background = n.fond, onBackground = n.encre,
        surface = n.surface, onSurface = n.encre,
        surfaceVariant = n.douce, onSurfaceVariant = n.gris,
        surfaceTint = n.surface,
        surfaceContainerLowest = n.surface, surfaceContainerLow = n.surface, surfaceContainer = n.surface,
        surfaceContainerHigh = n.surface, surfaceContainerHighest = n.douce,
        outline = n.traitNet, outlineVariant = n.trait,
        error = n.rouge, onError = n.rougeEncre,
        errorContainer = n.rougeDoux, onErrorContainer = n.rouge,
    )
}

/** Des angles de 4 à 8 dp, comme le site : pas de pilules. */
val FormeBouton = RoundedCornerShape(6.dp)

private val formes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(10.dp),
)

private val typographie = Typography(
    headlineLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 13.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun ThemeMyHousehold(
    sombre: Boolean = isSystemInDarkTheme(),
    contenu: @Composable () -> Unit,
) {
    val nuancier = if (sombre) NuancierSombre else NuancierClair
    val vue = LocalView.current

    if (!vue.isInEditMode) {
        SideEffect {
            // La barre d'état prend la couleur de la barre du haut : un seul bandeau vert foncé.
            val fenetre = (vue.context as Activity).window
            fenetre.statusBarColor = nuancier.rail.toArgb()
            WindowCompat.getInsetsController(fenetre, vue).isAppearanceLightStatusBars = false
        }
    }

    CompositionLocalProvider(LocalNuancier provides nuancier) {
        MaterialTheme(colorScheme = palette(nuancier, sombre), typography = typographie, shapes = formes, content = contenu)
    }
}

private val LocalNuancier = staticCompositionLocalOf { NuancierClair }

/** Les couleurs C6 du thème affiché (le réglage clair / sombre compris). */
@Composable
fun nuancier(): Nuancier = LocalNuancier.current

/** Couleurs qui ne tiennent pas dans une palette Material : états. */
@Composable
fun couleurAlerte(): Color = nuancier().alerte

@Composable
fun couleurAlerteFond(): Color = nuancier().alerteFond

@Composable
fun couleurSucces(): Color = nuancier().succes
