package pl.brokerstudy.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.brokerstudy.app.R

/** IBM Plex Sans (SIL OFL 1.1), bundled for offline use; full Polish character set. */
val Plex = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold),
    Font(R.font.plex_bold, FontWeight.Bold),
)

private fun s(size: Int, line: Int, w: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Plex, fontWeight = w, fontSize = size.sp, lineHeight = line.sp)

val AppTypography = Typography(
    displaySmall = s(34, 42, FontWeight.SemiBold),
    headlineMedium = s(28, 36, FontWeight.SemiBold),
    headlineSmall = s(24, 32, FontWeight.SemiBold),
    titleLarge = s(22, 28, FontWeight.SemiBold),
    titleMedium = s(17, 24, FontWeight.SemiBold),
    titleSmall = s(15, 20, FontWeight.SemiBold),
    bodyLarge = s(17, 26),
    bodyMedium = s(15, 22),
    bodySmall = s(13, 18),
    labelLarge = s(15, 20, FontWeight.Medium),
    labelMedium = s(13, 18, FontWeight.Medium),
    labelSmall = s(12, 16, FontWeight.Medium),
)

/** Question stem: a bit larger than body text, semibold; scales with the system font size. */
val QuestionTextStyle = s(19, 27, FontWeight.SemiBold)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)
