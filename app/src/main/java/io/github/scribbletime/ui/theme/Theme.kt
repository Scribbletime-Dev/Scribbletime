package io.github.scribbletime.ui.theme

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.scribbletime.R
import io.github.scribbletime.data.FontChoice
import io.github.scribbletime.data.TextSize

/**
 * The vintage diary palette: beige paper, ink, sepia, gold-brown and wax red.
 * Values match design/scribbletime-demo.html (see HANDOFF.md, "Approved design").
 */
@Immutable
data class VintageColors(
    val paper: Color,
    val paperDark: Color,
    val barTop: Color,
    val barBottom: Color,
    val ink: Color,
    val sepia: Color,
    val muted: Color,
    val gold: Color,
    val wax: Color,
    val onWax: Color,
    val line: Color,
    val rule: Color,
    val margin: Color,
    @DrawableRes val grain: Int,
)

val LightVintage = VintageColors(
    paper = Color(0xFFFBF7EE),
    paperDark = Color(0xFFF2EADB),
    barTop = Color(0xFFF4ECDB),
    barBottom = Color(0xFFECE2CD),
    ink = Color(0xFF2C2A33),
    sepia = Color(0xFF7A6649),
    muted = Color(0xFF7D6D55),
    gold = Color(0xFF6F5A3A),
    wax = Color(0xFFA8423A),
    onWax = Color(0xFFFFF6EA),
    line = Color(0x477A6649), // sepia at ~28 %
    rule = Color(0x38788CAA), // blue-grey at ~22 %
    margin = Color(0x59C45A50), // soft red at ~35 %
    grain = R.drawable.paper_grain_light,
)

val DarkVintage = VintageColors(
    paper = Color(0xFF26221C),
    paperDark = Color(0xFF2F2A22),
    barTop = Color(0xFF3A3227),
    barBottom = Color(0xFF332C22),
    ink = Color(0xFFECE3CF),
    sepia = Color(0xFFCBB894),
    muted = Color(0xFFA89A80),
    gold = Color(0xFFDCC79C),
    wax = Color(0xFFA8423A),
    onWax = Color(0xFFFFF6EA),
    line = Color(0x38CBB894),
    rule = Color(0x17EADBB8),
    margin = Color(0x66C45A50),
    grain = R.drawable.paper_grain_dark,
)

val LocalVintage = staticCompositionLocalOf { LightVintage }

private val LightColors = lightColorScheme(
    primary = Color(0xFFA8423A),
    onPrimary = Color(0xFFFFF6EA),
    primaryContainer = Color(0xFFE1D9CD),
    onPrimaryContainer = Color(0xFF2C2A33),
    secondary = Color(0xFF7A6649),
    onSecondary = Color(0xFFFFF6EA),
    secondaryContainer = Color(0xFFE1D9CD),
    onSecondaryContainer = Color(0xFF2C2A33),
    tertiary = Color(0xFF6F5A3A),
    onTertiary = Color(0xFFFFF6EA),
    background = Color(0xFFFBF7EE),
    onBackground = Color(0xFF2C2A33),
    surface = Color(0xFFFBF7EE),
    onSurface = Color(0xFF2C2A33),
    surfaceVariant = Color(0xFFF2EADB),
    onSurfaceVariant = Color(0xFF7D6D55),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFF7F1E4),
    surfaceContainer = Color(0xFFF2EADB),
    surfaceContainerHigh = Color(0xFFEDE4D3),
    surfaceContainerHighest = Color(0xFFE7DDCA),
    outline = Color(0xFFB5A58A),
    outlineVariant = Color(0xFFD7CEC0),
    inverseSurface = Color(0xFF3A3227),
    inverseOnSurface = Color(0xFFF2EADB),
    inversePrimary = Color(0xFFE8B0A8),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    // Wax red in both modes, as in the demo.
    primary = Color(0xFFA8423A),
    onPrimary = Color(0xFFFFF6EA),
    primaryContainer = Color(0xFF3D352A),
    onPrimaryContainer = Color(0xFFECE3CF),
    secondary = Color(0xFFCBB894),
    onSecondary = Color(0xFF2A2218),
    secondaryContainer = Color(0xFF3D352A),
    onSecondaryContainer = Color(0xFFECE3CF),
    tertiary = Color(0xFFDCC79C),
    onTertiary = Color(0xFF2A2218),
    background = Color(0xFF26221C),
    onBackground = Color(0xFFECE3CF),
    surface = Color(0xFF26221C),
    onSurface = Color(0xFFECE3CF),
    surfaceVariant = Color(0xFF2F2A22),
    onSurfaceVariant = Color(0xFFA89A80),
    surfaceContainerLowest = Color(0xFF1F1B16),
    surfaceContainerLow = Color(0xFF2A251E),
    surfaceContainer = Color(0xFF2F2A22),
    surfaceContainerHigh = Color(0xFF37312A),
    surfaceContainerHighest = Color(0xFF3F382F),
    outline = Color(0xFF7A6D58),
    outlineVariant = Color(0xFF3F382D),
    inverseSurface = Color(0xFFECE3CF),
    inverseOnSurface = Color(0xFF26221C),
    inversePrimary = Color(0xFFE08A7F),
    error = Color(0xFFF2B8B5),
)

// ---- Fonts (bundled in res/font, subsetted static instances; see THIRD_PARTY_NOTICES.md) ----

private val Literata = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal),
    Font(R.font.literata_semibold, FontWeight.SemiBold),
    Font(R.font.literata_italic, FontWeight.Normal, FontStyle.Italic),
)
private val EbGaramond = FontFamily(
    Font(R.font.ebgaramond_regular, FontWeight.Normal),
    Font(R.font.ebgaramond_semibold, FontWeight.SemiBold),
    Font(R.font.ebgaramond_italic, FontWeight.Normal, FontStyle.Italic),
)
private val Caveat = FontFamily(
    Font(R.font.caveat_regular, FontWeight.Normal),
    Font(R.font.caveat_semibold, FontWeight.SemiBold),
)
private val CourierPrime = FontFamily(
    Font(R.font.courierprime_regular, FontWeight.Normal),
    Font(R.font.courierprime_bold, FontWeight.Bold),
    Font(R.font.courierprime_italic, FontWeight.Normal, FontStyle.Italic),
)
private val NunitoSans = FontFamily(
    Font(R.font.nunitosans_regular, FontWeight.Normal),
    Font(R.font.nunitosans_semibold, FontWeight.SemiBold),
    Font(R.font.nunitosans_italic, FontWeight.Normal, FontStyle.Italic),
)

/** Old-print lettering, used only for the app name. */
val BrandFont = FontFamily(Font(R.font.imfell_regular, FontWeight.Normal))

/** Font family and its size correction (Caveat runs small, so it is drawn larger). */
fun fontFor(choice: FontChoice): Pair<FontFamily, Float> = when (choice) {
    FontChoice.CLEAR -> Literata to 1f
    FontChoice.CLASSIC -> EbGaramond to 1.08f
    FontChoice.HANDWRITING -> Caveat to 1.35f
    FontChoice.TYPEWRITER -> CourierPrime to 0.98f
    FontChoice.MODERN -> NunitoSans to 1f
}

private fun TextStyle.scaled(family: FontFamily, k: Float) =
    copy(fontFamily = family, fontSize = fontSize * k, lineHeight = lineHeight * k)

/** Material type scale in the chosen font and size. */
fun vintageTypography(choice: FontChoice, size: TextSize): Typography {
    val (family, fix) = fontFor(choice)
    val k = fix * size.scale
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.scaled(family, k),
        displayMedium = base.displayMedium.scaled(family, k),
        displaySmall = base.displaySmall.scaled(family, k),
        headlineLarge = base.headlineLarge.scaled(family, k),
        headlineMedium = base.headlineMedium.scaled(family, k),
        headlineSmall = base.headlineSmall.scaled(family, k),
        titleLarge = base.titleLarge.scaled(family, k).copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.scaled(family, k).copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.scaled(family, k).copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.scaled(family, k),
        bodyMedium = base.bodyMedium.scaled(family, k),
        bodySmall = base.bodySmall.scaled(family, k),
        labelLarge = base.labelLarge.scaled(family, k),
        labelMedium = base.labelMedium.scaled(family, k),
        labelSmall = base.labelSmall.scaled(family, k),
    )
}

@Composable
fun ScribbletimeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    font: FontChoice = FontChoice.CLEAR,
    textSize: TextSize = TextSize.MEDIUM,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    val typography = remember(font, textSize) { vintageTypography(font, textSize) }
    CompositionLocalProvider(LocalVintage provides if (darkTheme) DarkVintage else LightVintage) {
        MaterialTheme(colorScheme = colors, typography = typography) {
            // Screens draw on transparent surfaces over the paper; without this, text falls back to black.
            CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
        }
    }
}
