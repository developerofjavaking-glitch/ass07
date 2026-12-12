package raigen.audiovoicechanger.backgrod.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RaigenDarkColorScheme = darkColorScheme(
    primary = StudioColors.Primary,
    onPrimary = StudioColors.OnPrimary,
    primaryContainer = StudioColors.PrimaryCont,
    onPrimaryContainer = StudioColors.OnPrimaryCont,
    secondary = StudioColors.Green,
    onSecondary = StudioColors.Bg,
    secondaryContainer = StudioColors.GreenCont,
    onSecondaryContainer = StudioColors.Green,
    tertiary = StudioColors.Amber,
    onTertiary = StudioColors.Bg,
    tertiaryContainer = StudioColors.AmberCont,
    onTertiaryContainer = StudioColors.Amber,
    background = StudioColors.Bg,
    onBackground = StudioColors.Txt,
    surface = StudioColors.Surface,
    onSurface = StudioColors.Txt,
    surfaceVariant = StudioColors.SurfaceHigh,
    onSurfaceVariant = StudioColors.Sub,
    surfaceContainerLowest = StudioColors.Bg,
    surfaceContainerLow = StudioColors.NavBg,
    surfaceContainer = StudioColors.Surface,
    surfaceContainerHigh = StudioColors.SurfaceHigh,
    surfaceContainerHighest = StudioColors.SurfaceHighest,
    outline = StudioColors.Line,
    outlineVariant = StudioColors.Line,
    error = StudioColors.Red,
    onError = StudioColors.Bg,
    errorContainer = StudioColors.RedCont,
    onErrorContainer = StudioColors.Red
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RaigenAudixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RaigenDarkColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
