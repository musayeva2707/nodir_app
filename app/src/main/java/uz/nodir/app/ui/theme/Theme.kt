package uz.nodir.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = NodirColors.Primary,
    onPrimary = Color.White,
    primaryContainer = NodirColors.PrimarySoft,
    onPrimaryContainer = NodirColors.Primary,
    secondary = NodirColors.AccentGold,
    onSecondary = Color.White,
    secondaryContainer = NodirColors.GoldSoft,
    onSecondaryContainer = NodirColors.GoldText,
    tertiary = NodirColors.GoldText,
    background = NodirColors.Background,
    onBackground = NodirColors.TextPrimary,
    surface = NodirColors.Surface,
    onSurface = NodirColors.TextPrimary,
    surfaceVariant = NodirColors.SurfaceAlt,
    onSurfaceVariant = NodirColors.TextSecondary,
    surfaceContainerLowest = NodirColors.Surface,
    surfaceContainerLow = NodirColors.Surface,
    surfaceContainer = NodirColors.Surface,
    surfaceContainerHigh = NodirColors.Surface,
    surfaceContainerHighest = NodirColors.SurfaceAlt,
    outline = NodirColors.Border,
    outlineVariant = NodirColors.Border,
    error = NodirColors.Error,
    onError = Color.White,
)

/** Corner radius tokens: cards and images 16, buttons and inputs 12, chips fully rounded. */
object NodirShapes {
    val Card = RoundedCornerShape(16.dp)
    val Button = RoundedCornerShape(12.dp)
    val Input = RoundedCornerShape(12.dp)
    val Chip = RoundedCornerShape(50)
    val Sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

@Composable
fun NodirTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = NodirTypography,
        shapes = Shapes(
            small = NodirShapes.Button,
            medium = NodirShapes.Card,
            large = NodirShapes.Card,
        ),
        content = content,
    )
}
