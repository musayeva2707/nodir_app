package uz.nodir.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import uz.nodir.app.R

/** Manrope (variable font): the UI font. Weight maps onto the font's wght axis. */
val Manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Normal),
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.SemiBold),
    Font(R.font.manrope, FontWeight.Bold),
    Font(R.font.manrope, FontWeight.ExtraBold),
)

/** Playfair Display: only for large titles (Home, empty states, splash). */
val Playfair = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
)

object NodirType {
    val Display = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp)
    val Title1 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp)
    val Title2 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    val Title3 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp)
    val Body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    val BodySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val Caption = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val Button = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
    val Price = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
    )
}

val NodirTypography = Typography(
    displayLarge = NodirType.Display,
    displayMedium = NodirType.Display,
    displaySmall = NodirType.Display.copy(fontSize = 28.sp, lineHeight = 36.sp),
    headlineLarge = NodirType.Title1,
    headlineMedium = NodirType.Title1,
    headlineSmall = NodirType.Title2,
    titleLarge = NodirType.Title2,
    titleMedium = NodirType.Title3,
    titleSmall = NodirType.Title3.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = NodirType.Body,
    bodyMedium = NodirType.Body,
    bodySmall = NodirType.BodySmall,
    labelLarge = NodirType.Button,
    labelMedium = NodirType.Caption,
    labelSmall = NodirType.Caption.copy(fontSize = 11.sp),
)
