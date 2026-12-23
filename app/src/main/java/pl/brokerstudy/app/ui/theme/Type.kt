package pl.brokerstudy.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pl.brokerstudy.app.R

/** Plus Jakarta Sans (SIL OFL 1.1), one variable font bundled for offline use; full Polish character set. */
@OptIn(ExperimentalTextApi::class)
private fun jakarta(w: FontWeight) = Font(R.font.jakarta, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
val Jakarta = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map(::jakarta))

private fun s(size: Int, line: Int, w: FontWeight = FontWeight.Normal) =
    // The font has narrow word spaces; slight tracking keeps long legal text easy to read.
    TextStyle(fontFamily = Jakarta, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = if (size <= 19) 0.02.em else 0.sp)

val AppTypography = Typography(
    displayMedium = s(48, 52, FontWeight.ExtraBold).copy(letterSpacing = (-1.5).sp),
    displaySmall = s(38, 44, FontWeight.ExtraBold).copy(letterSpacing = (-1).sp),
    headlineMedium = s(28, 36, FontWeight.ExtraBold).copy(letterSpacing = (-0.5).sp),
    headlineSmall = s(28, 36, FontWeight.ExtraBold).copy(letterSpacing = (-0.4).sp),
    titleLarge = s(21, 28, FontWeight.Bold),
    titleMedium = s(17, 24, FontWeight.Bold),
    titleSmall = s(15, 20, FontWeight.SemiBold),
    bodyLarge = s(16, 26),
    bodyMedium = s(15, 22),
    bodySmall = s(13, 18),
    labelLarge = s(15, 20, FontWeight.SemiBold),
    labelMedium = s(13, 18, FontWeight.Medium),
    labelSmall = s(12, 16, FontWeight.Medium),
)

/** Question stem: a bit larger than body text, semibold; scales with the system font size. */
val QuestionTextStyle = s(20, 30, FontWeight.Bold)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)
