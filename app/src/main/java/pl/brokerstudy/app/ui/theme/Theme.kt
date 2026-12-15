package pl.brokerstudy.app.ui.theme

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
    primary = Color(0xFF1E3A8A), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFDBE4FF), onPrimaryContainer = Color(0xFF0F1E4D),
    secondary = Color(0xFF334155), onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFE2E8F0), onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFA16207), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF713F12),
    background = Color(0xFFF8FAFC), onBackground = Color(0xFF020617), surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8ECF1), onSurfaceVariant = Color(0xFF475569), outline = Color(0xFF64748B), outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFB91C1C), onError = Color(0xFFFFFFFF), errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF8FAFC), surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8ECF1), surfaceContainerHighest = Color(0xFFE2E8F0),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA5BFFF), onPrimary = Color(0xFF0B1B4A), primaryContainer = Color(0xFF23396F), onPrimaryContainer = Color(0xFFDBE4FF),
    secondary = Color(0xFFCBD5E1), onSecondary = Color(0xFF0F172A), secondaryContainer = Color(0xFF334155), onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF3A2600), tertiaryContainer = Color(0xFF4A3305), onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0B1120), onBackground = Color(0xFFE2E8F0), surface = Color(0xFF111827), onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF1E293B), onSurfaceVariant = Color(0xFFCBD5E1), outline = Color(0xFF8492A6), outlineVariant = Color(0xFF334155),
    error = Color(0xFFFCA5A5), onError = Color(0xFF450A0A), errorContainer = Color(0xFF3B1515), onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = Color(0xFF0B1120), surfaceContainerLow = Color(0xFF0F172A), surfaceContainer = Color(0xFF111827),
    surfaceContainerHigh = Color(0xFF1E293B), surfaceContainerHighest = Color(0xFF273449),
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
