package app.johnhennis.obstweinrechner.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight,
        fontSize = size.sp, lineHeight = line.sp)

val Typography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 30.sp,
        lineHeight = 36.sp, fontWeight = FontWeight.Medium),
    headlineMedium = sans(26, 32, FontWeight.SemiBold),
    headlineSmall = sans(22, 28, FontWeight.SemiBold),
    titleLarge = sans(20, 26, FontWeight.SemiBold),
    titleMedium = sans(16, 22, FontWeight.SemiBold),
    titleSmall = sans(14, 20, FontWeight.SemiBold),
    bodyLarge = sans(16, 22),
    bodyMedium = sans(14, 20),
    bodySmall = sans(12, 17),
    labelLarge = sans(14, 20, FontWeight.Medium),
    labelMedium = sans(12, 16, FontWeight.Medium),
    labelSmall = sans(11, 15, FontWeight.Medium)
)
