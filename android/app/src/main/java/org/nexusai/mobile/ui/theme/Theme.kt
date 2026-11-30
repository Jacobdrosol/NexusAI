package org.nexusai.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.nexusai.mobile.AppTheme

@Immutable
data class NexusColors(
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceSunk: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val rule: Color,
    val ruleStrong: Color,
    val signal: Color,
    val onSignal: Color,
    val signalSoft: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerSoft: Color,
)

/**
 * NexusAI product palette, sampled from the current web dashboard
 * (`dashboard/static/style.css`). Deep navy surfaces, cool white ink, a teal
 * brand and an amber accent, with red reserved for destructive states. The
 * light theme is the cool-paper counterpart; it is not on the website yet.
 */
val LightNexusColors = NexusColors(
    canvas = Color(0xFFEEF3F9),
    surface = Color(0xFFF8FBFE),
    surfaceMuted = Color(0xFFE2EAF2),
    surfaceSunk = Color(0xFFD3DFEA),
    ink = Color(0xFF0E1B29),
    inkMuted = Color(0xFF4F6378),
    inkFaint = Color(0xFF7C8FA4),
    rule = Color(0xFFC7D4E1),
    ruleStrong = Color(0xFFA7B8CA),
    signal = Color(0xFF0F766E),
    onSignal = Color(0xFFF0FDFA),
    signalSoft = Color(0xFFCCFBF1),
    accent = Color(0xFFB45309),
    onAccent = Color(0xFFFFFBEB),
    accentSoft = Color(0xFFFEF3C7),
    danger = Color(0xFFB91C1C),
    onDanger = Color(0xFFFEF2F2),
    dangerSoft = Color(0xFFFEE2E2),
)

val DarkNexusColors = NexusColors(
    canvas = Color(0xFF0A121C),
    surface = Color(0xFF162233),
    surfaceMuted = Color(0xFF1D2A3D),
    surfaceSunk = Color(0xFF0F1A28),
    ink = Color(0xFFE2EBF7),
    inkMuted = Color(0xFF9FB0C8),
    inkFaint = Color(0xFF6F819B),
    rule = Color(0xFF2A3B52),
    ruleStrong = Color(0xFF3B4F6A),
    signal = Color(0xFF2DD4BF),
    onSignal = Color(0xFF04231F),
    signalSoft = Color(0xFF0F2F2C),
    accent = Color(0xFFF59E0B),
    onAccent = Color(0xFF2A1A05),
    accentSoft = Color(0xFF3A2A0E),
    danger = Color(0xFFF87171),
    onDanger = Color(0xFF2A0B0B),
    dangerSoft = Color(0xFF3B1518),
)

val LocalNexusColors = staticCompositionLocalOf { LightNexusColors }

object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 6.dp
    val md = 10.dp
    val lg = 14.dp
    val xl = 20.dp
    val xxl = 28.dp
    val xxxl = 40.dp
}

private fun TextStyle.tight() = copy(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

val NexusTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Bitter,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.4).sp,
    ).tight(),
    headlineLarge = TextStyle(
        fontFamily = Bitter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.2).sp,
    ).tight(),
    headlineMedium = TextStyle(
        fontFamily = Bitter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ).tight(),
    headlineSmall = TextStyle(
        fontFamily = Bitter,
        fontWeight = FontWeight.Medium,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ).tight(),
    titleLarge = TextStyle(
        fontFamily = Bitter,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ).tight(),
    titleMedium = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ).tight(),
    titleSmall = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ).tight(),
    bodyLarge = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Karla,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceMono,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    ),
)

val MonoLabel = TextStyle(
    fontFamily = SpaceMono,
    fontWeight = FontWeight.Normal,
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.8.sp,
)

val MonoMeta = TextStyle(
    fontFamily = SpaceMono,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp,
)

val MonoCode = TextStyle(
    fontFamily = SpaceMono,
    fontWeight = FontWeight.Normal,
    fontSize = 12.5.sp,
    lineHeight = 19.sp,
)

fun nexusColorScheme(dark: Boolean): ColorScheme {
    val c = if (dark) DarkNexusColors else LightNexusColors
    return if (dark) {
        darkColorScheme(
            primary = c.signal,
            onPrimary = c.onSignal,
            primaryContainer = c.signalSoft,
            onPrimaryContainer = c.ink,
            secondary = c.accent,
            onSecondary = c.onAccent,
            tertiary = c.accent,
            onTertiary = c.onAccent,
            background = c.canvas,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            surfaceVariant = c.surfaceMuted,
            onSurfaceVariant = c.inkMuted,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surfaceMuted,
            surfaceContainerHighest = c.surfaceSunk,
            outline = c.ruleStrong,
            outlineVariant = c.rule,
            error = c.danger,
            onError = c.onDanger,
            inverseSurface = c.ink,
            inverseOnSurface = c.canvas,
        )
    } else {
        lightColorScheme(
            primary = c.signal,
            onPrimary = c.onSignal,
            primaryContainer = c.signalSoft,
            onPrimaryContainer = c.ink,
            secondary = c.accent,
            onSecondary = c.onAccent,
            tertiary = c.accent,
            onTertiary = c.onAccent,
            background = c.canvas,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            surfaceVariant = c.surfaceMuted,
            onSurfaceVariant = c.inkMuted,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surfaceMuted,
            surfaceContainerHighest = c.surfaceSunk,
            outline = c.ruleStrong,
            outlineVariant = c.rule,
            error = c.danger,
            onError = c.onDanger,
            inverseSurface = c.ink,
            inverseOnSurface = c.canvas,
        )
    }
}

@Composable
fun NexusTheme(
    theme: AppTheme,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val dark = when (theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
    }
    val colors = if (dark) DarkNexusColors else LightNexusColors
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(currentDensity.density, currentDensity.fontScale * fontScale)
    CompositionLocalProvider(
        LocalNexusColors provides colors,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = nexusColorScheme(dark),
            typography = NexusTypography,
            content = content,
        )
    }
}

val MaterialTheme.nexus: NexusColors
    @Composable get() = LocalNexusColors.current
