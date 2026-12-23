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
    primary = Color(0xFF5B3DF0), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFE6E0FF), onPrimaryContainer = Color(0xFF23107A),
    secondary = Color(0xFF4A4568), onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFECE8FB), onSecondaryContainer = Color(0xFF221C44),
    tertiary = Color(0xFF8A5A00), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFFFEBC2), onTertiaryContainer = Color(0xFF573800),
    background = Color(0xFFF6F4FE), onBackground = Color(0xFF140F2B), surface = Color(0xFFFFFFFF), onSurface = Color(0xFF17122E),
    surfaceVariant = Color(0xFFECE8F8), onSurfaceVariant = Color(0xFF524C70), outline = Color(0xFF746E92), outlineVariant = Color(0xFFE2DDF3),
    error = Color(0xFFB91C1C), onError = Color(0xFFFFFFFF), errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1EDFD), surfaceContainerHighest = Color(0xFFE7E1F8),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFBFB0FF), onPrimary = Color(0xFF23107A), primaryContainer = Color(0xFF4630B8), onPrimaryContainer = Color(0xFFECE6FF),
    secondary = Color(0xFFCFC8EC), onSecondary = Color(0xFF0F172A), secondaryContainer = Color(0xFF2E2852), onSecondaryContainer = Color(0xFFE6E0FF),
    tertiary = Color(0xFFFFC766), onTertiary = Color(0xFF3A2500), tertiaryContainer = Color(0xFF4E3500), onTertiaryContainer = Color(0xFFFFE3AE),
    background = Color(0xFF0C0918), onBackground = Color(0xFFEFEBFF), surface = Color(0xFF1A162C), onSurface = Color(0xFFF0ECFF),
    surfaceVariant = Color(0xFF292342), onSurfaceVariant = Color(0xFFC6BFE2), outline = Color(0xFF8C84AD), outlineVariant = Color(0xFF352E54),
    error = Color(0xFFFCA5A5), onError = Color(0xFF450A0A), errorContainer = Color(0xFF3B1515), onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = Color(0xFF0C0918), surfaceContainerLow = Color(0xFF1A162C), surfaceContainer = Color(0xFF1A162C),
    surfaceContainerHigh = Color(0xFF241F3C), surfaceContainerHighest = Color(0xFF302950),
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

object Brand {
    val gold = Color(0xFFFFD27A)
}

/** Gradient accents, the same in both themes. White text passes 4.5:1 on both ends of each. */
enum class Accent(val start: Color, val end: Color) {
    Violet(Color(0xFF6A45F5), Color(0xFF4326C9)),
    Rose(Color(0xFFD13272), Color(0xFFA81F78)),
    Teal(Color(0xFF0A7F78), Color(0xFF075E78)),
    Amber(Color(0xFFB45A08), Color(0xFF93400E)),
    Blue(Color(0xFF2F6BEB), Color(0xFF2546C4)),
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
