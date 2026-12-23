package pl.brokerstudy.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Tokens: design-system/broker-knf/tokens.json (contrast verified by scripts/check_contrast.py).
private val Light = lightColorScheme(
    primary = Color(0xFF27348B), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFE1E6FF), onPrimaryContainer = Color(0xFF111A52),
    secondary = Color(0xFF334155), onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFE9ECF8), onSecondaryContainer = Color(0xFF1A2145),
    tertiary = Color(0xFF8A6414), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFFBF0D5), onTertiaryContainer = Color(0xFF5A3F06),
    background = Color(0xFFF5F6FB), onBackground = Color(0xFF0B1026), surface = Color(0xFFFFFFFF), onSurface = Color(0xFF11162B),
    surfaceVariant = Color(0xFFECEEF6), onSurfaceVariant = Color(0xFF4A5170), outline = Color(0xFF6B7390), outlineVariant = Color(0xFFDFE3EF),
    error = Color(0xFFB91C1C), onError = Color(0xFFFFFFFF), errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F2FA), surfaceContainerHighest = Color(0xFFE6E9F5),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB7C3FF), onPrimary = Color(0xFF101B57), primaryContainer = Color(0xFF2B388A), onPrimaryContainer = Color(0xFFE1E6FF),
    secondary = Color(0xFFCBD5E1), onSecondary = Color(0xFF0F172A), secondaryContainer = Color(0xFF232C50), onSecondaryContainer = Color(0xFFDDE2FA),
    tertiary = Color(0xFFE9C46A), onTertiary = Color(0xFF2A1D00), tertiaryContainer = Color(0xFF43340F), onTertiaryContainer = Color(0xFFFBE7B5),
    background = Color(0xFF070B16), onBackground = Color(0xFFE6E9F7), surface = Color(0xFF10162A), onSurface = Color(0xFFE8EBF7),
    surfaceVariant = Color(0xFF1A2240), onSurfaceVariant = Color(0xFFBAC2DE), outline = Color(0xFF7D87AB), outlineVariant = Color(0xFF29325A),
    error = Color(0xFFFCA5A5), onError = Color(0xFF450A0A), errorContainer = Color(0xFF3B1515), onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = Color(0xFF070B16), surfaceContainerLow = Color(0xFF10162A), surfaceContainer = Color(0xFF10162A),
    surfaceContainerHigh = Color(0xFF182040), surfaceContainerHighest = Color(0xFF212B52),
)

/** Semantic colours not covered by Material 3 roles. Meaning is always also given by an icon and text. */
@Immutable
data class StatusColors(
    val correct: Color, val correctContainer: Color, val onCorrectContainer: Color,
    val incorrect: Color, val incorrectContainer: Color, val onIncorrectContainer: Color,
    val review: Color, val reviewContainer: Color, val onReviewContainer: Color,
    val info: Color, val infoContainer: Color, val onInfoContainer: Color,
)

private val LightStatus = StatusColors(
    Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFF14532D),
    Color(0xFFB91C1C), Color(0xFFFEE2E2), Color(0xFF7F1D1D),
    Color(0xFFB45309), Color(0xFFFEF3C7), Color(0xFF78350F),
    Color(0xFF0369A1), Color(0xFFE0F2FE), Color(0xFF0C4A6E),
)
private val DarkStatus = StatusColors(
    Color(0xFF4ADE80), Color(0xFF12351F), Color(0xFFBBF7D0),
    Color(0xFFF87171), Color(0xFF3B1515), Color(0xFFFECACA),
    Color(0xFFFBBF24), Color(0xFF3A2A06), Color(0xFFFDE68A),
    Color(0xFF7DD3FC), Color(0xFF0C2D44), Color(0xFFBAE6FD),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

/** Brand accents for the hero card and icon; the same in both themes. */
object Brand {
    val heroStart = Color(0xFF0F1840)
    val heroEnd = Color(0xFF2F3FA8)
    val onHero = Color(0xFFFFFFFF)
    val onHeroMuted = Color(0xFFCDD5F8)
    val gold = Color(0xFFF0CE84)
    val onGold = Color(0xFF2A1D00)
}

/** Motion tokens. Compose scales them with the system animator setting, so "remove animations" is respected. */
object Motion {
    const val FAST = 180
    const val MEDIUM = 320
    const val SLOW = 900
    val emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val readingMaxWidth = 640.dp
}

@Composable
fun BrokerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStatusColors provides if (darkTheme) DarkStatus else LightStatus) {
        MaterialTheme(colorScheme = if (darkTheme) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
