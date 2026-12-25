package com.adesk.app.core.design.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.adesk.app.core.datastore.AppTheme

private val AiDeskShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurface,
    surfaceContainerHighest = LightSurfaceVariant,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightText,
    outline = LightOutline,
    error = LightError
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurface,
    surfaceContainerHighest = DarkSurfaceVariant,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkText,
    outline = DarkOutline,
    error = DarkError
)

private val WarmColors = lightColorScheme(
    primary = WarmPrimary,
    onPrimary = WarmOnPrimary,
    background = WarmBackground,
    onBackground = WarmText,
    surface = WarmSurface,
    onSurface = WarmText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmTextSecondary,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = WarmSurface,
    surfaceContainer = WarmSurface,
    surfaceContainerHigh = WarmSurface,
    surfaceContainerHighest = WarmSurfaceVariant,
    secondaryContainer = WarmSurfaceVariant,
    onSecondaryContainer = WarmText,
    outline = WarmOutline,
    error = WarmError
)

private val MidnightColors = darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = MidnightOnPrimary,
    background = MidnightBackground,
    onBackground = MidnightText,
    surface = MidnightSurface,
    onSurface = MidnightText,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MidnightTextSecondary,
    surfaceContainerLowest = MidnightBackground,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurface,
    surfaceContainerHigh = MidnightSurface,
    surfaceContainerHighest = MidnightSurfaceVariant,
    secondaryContainer = MidnightSurfaceVariant,
    onSecondaryContainer = MidnightText,
    outline = MidnightOutline,
    error = MidnightError
)

private val GraphiteColors = darkColorScheme(
    primary = GraphitePrimary,
    onPrimary = GraphiteOnPrimary,
    background = GraphiteBackground,
    onBackground = GraphiteText,
    surface = GraphiteSurface,
    onSurface = GraphiteText,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = GraphiteTextSecondary,
    surfaceContainerLowest = GraphiteBackground,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteSurface,
    surfaceContainerHigh = GraphiteSurface,
    surfaceContainerHighest = GraphiteSurfaceVariant,
    secondaryContainer = GraphiteSurfaceVariant,
    onSecondaryContainer = GraphiteText,
    outline = GraphiteOutline,
    error = GraphiteError
)

private val OceanColors = darkColorScheme(
    primary = OceanPrimary,
    onPrimary = OceanOnPrimary,
    background = OceanBackground,
    onBackground = OceanText,
    surface = OceanSurface,
    onSurface = OceanText,
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = OceanTextSecondary,
    surfaceContainerLowest = OceanBackground,
    surfaceContainerLow = OceanSurface,
    surfaceContainer = OceanSurface,
    surfaceContainerHigh = OceanSurface,
    surfaceContainerHighest = OceanSurfaceVariant,
    secondaryContainer = OceanSurfaceVariant,
    onSecondaryContainer = OceanText,
    outline = OceanOutline,
    error = OceanError
)

private val IvoryColors = lightColorScheme(
    primary = IvoryPrimary,
    onPrimary = IvoryOnPrimary,
    background = IvoryBackground,
    onBackground = IvoryText,
    surface = IvorySurface,
    onSurface = IvoryText,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = IvoryTextSecondary,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = IvorySurface,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = IvorySurface,
    surfaceContainerHighest = IvorySurfaceVariant,
    secondaryContainer = IvorySurfaceVariant,
    onSecondaryContainer = IvoryText,
    outline = IvoryOutline,
    error = IvoryError
)

private val BordeauxColors = darkColorScheme(
    primary = BordeauxPrimary,
    onPrimary = BordeauxOnPrimary,
    background = BordeauxBackground,
    onBackground = BordeauxText,
    surface = BordeauxSurface,
    onSurface = BordeauxText,
    surfaceVariant = BordeauxSurfaceVariant,
    onSurfaceVariant = BordeauxTextSecondary,
    surfaceContainerLowest = BordeauxBackground,
    surfaceContainerLow = BordeauxSurface,
    surfaceContainer = BordeauxSurface,
    surfaceContainerHigh = BordeauxSurface,
    surfaceContainerHighest = BordeauxSurfaceVariant,
    secondaryContainer = BordeauxSurfaceVariant,
    onSecondaryContainer = BordeauxText,
    outline = BordeauxOutline,
    error = BordeauxError
)

private val SageColors = lightColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    background = SageBackground,
    onBackground = SageText,
    surface = SageSurface,
    onSurface = SageText,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = SageTextSecondary,
    surfaceContainerLowest = SageSurface,
    surfaceContainerLow = SageSurface,
    surfaceContainer = SageSurface,
    surfaceContainerHigh = SageSurface,
    surfaceContainerHighest = SageSurfaceVariant,
    secondaryContainer = SageSurfaceVariant,
    onSecondaryContainer = SageText,
    outline = SageOutline,
    error = SageError
)

private val PlatinumColors = lightColorScheme(
    primary = PlatinumPrimary,
    onPrimary = PlatinumOnPrimary,
    background = PlatinumBackground,
    onBackground = PlatinumText,
    surface = PlatinumSurface,
    onSurface = PlatinumText,
    surfaceVariant = PlatinumSurfaceVariant,
    onSurfaceVariant = PlatinumTextSecondary,
    surfaceContainerLowest = PlatinumSurface,
    surfaceContainerLow = PlatinumSurface,
    surfaceContainer = PlatinumSurface,
    surfaceContainerHigh = PlatinumSurface,
    surfaceContainerHighest = PlatinumSurfaceVariant,
    secondaryContainer = PlatinumSurfaceVariant,
    onSecondaryContainer = PlatinumText,
    outline = PlatinumOutline,
    error = PlatinumError
)

data class ThemeSwatch(
    val background: Color,
    val surface: Color,
    val primary: Color
)

fun isDarkTheme(theme: AppTheme, systemDark: Boolean): Boolean = when (theme) {
    AppTheme.SYSTEM -> systemDark
    AppTheme.LIGHT, AppTheme.WARM, AppTheme.IVORY, AppTheme.SAGE, AppTheme.PLATINUM -> false
    AppTheme.DARK, AppTheme.MIDNIGHT, AppTheme.GRAPHITE, AppTheme.AMOLED, AppTheme.OCEAN, AppTheme.BORDEAUX -> true
}

private fun colorSchemeFor(theme: AppTheme, systemDark: Boolean): ColorScheme = when (theme) {
    AppTheme.SYSTEM -> if (systemDark) DarkColors else LightColors
    AppTheme.LIGHT -> LightColors
    AppTheme.DARK -> DarkColors
    AppTheme.WARM -> WarmColors
    AppTheme.MIDNIGHT -> MidnightColors
    AppTheme.GRAPHITE -> GraphiteColors
    AppTheme.AMOLED -> AmoledColors
    AppTheme.OCEAN -> OceanColors
    AppTheme.IVORY -> IvoryColors
    AppTheme.BORDEAUX -> BordeauxColors
    AppTheme.SAGE -> SageColors
    AppTheme.PLATINUM -> PlatinumColors
}

fun themeSwatch(theme: AppTheme, systemDark: Boolean): ThemeSwatch = when (theme) {
    AppTheme.SYSTEM -> themeSwatch(if (systemDark) AppTheme.DARK else AppTheme.LIGHT, systemDark)
    AppTheme.LIGHT -> ThemeSwatch(LightBackground, LightSurface, LightPrimary)
    AppTheme.DARK -> ThemeSwatch(DarkBackground, DarkSurface, DarkPrimary)
    AppTheme.WARM -> ThemeSwatch(WarmBackground, WarmSurface, WarmPrimary)
    AppTheme.MIDNIGHT -> ThemeSwatch(MidnightBackground, MidnightSurface, MidnightPrimary)
    AppTheme.GRAPHITE -> ThemeSwatch(GraphiteBackground, GraphiteSurface, GraphitePrimary)
    AppTheme.AMOLED -> ThemeSwatch(AmoledBackground, AmoledSurface, AmoledPrimary)
    AppTheme.OCEAN -> ThemeSwatch(OceanBackground, OceanSurface, OceanPrimary)
    AppTheme.IVORY -> ThemeSwatch(IvoryBackground, IvorySurface, IvoryPrimary)
    AppTheme.BORDEAUX -> ThemeSwatch(BordeauxBackground, BordeauxSurface, BordeauxPrimary)
    AppTheme.SAGE -> ThemeSwatch(SageBackground, SageSurface, SagePrimary)
    AppTheme.PLATINUM -> ThemeSwatch(PlatinumBackground, PlatinumSurface, PlatinumPrimary)
}

/**
 * Dynamic color отключён намеренно:
 * деловой вид должен быть одинаковым на всех устройствах.
 */
@Composable
fun AIDeskTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val effectiveDark = isDarkTheme(theme, darkTheme)
    val colorScheme = colorSchemeFor(theme, darkTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !effectiveDark
            controller.isAppearanceLightNavigationBars = !effectiveDark
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AiDeskTypography,
        shapes = AiDeskShapes,
        content = content
    )
}
