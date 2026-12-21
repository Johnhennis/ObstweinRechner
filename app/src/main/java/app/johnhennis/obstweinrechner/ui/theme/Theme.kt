package app.johnhennis.obstweinrechner.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFF69263D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF4DDE4),
    onPrimaryContainer = Color(0xFF421728),
    secondary = Color(0xFF795B32),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E5CF),
    onSecondaryContainer = Color(0xFF3F2B14),
    tertiary = Color(0xFF47634A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEBDD),
    onTertiaryContainer = Color(0xFF244229),
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF30262A),
    surface = Color(0xFFFFFCF8),
    onSurface = Color(0xFF30262A),
    surfaceVariant = Color(0xFFF1E7DF),
    onSurfaceVariant = Color(0xFF5C5052),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F3ED),
    surfaceContainer = Color(0xFFF4EEE7),
    surfaceContainerHigh = Color(0xFFEEE5DC),
    surfaceContainerHighest = Color(0xFFE9DED5),
    outline = Color(0xFF8A7778),
    outlineVariant = Color(0xFFD9C9C4),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF0B5CA),
    onPrimary = Color(0xFF512034),
    primaryContainer = Color(0xFF69263D),
    onPrimaryContainer = Color(0xFFFFE0EA),
    secondary = Color(0xFFDDBD88),
    onSecondary = Color(0xFF3F2B14),
    secondaryContainer = Color(0xFF594426),
    onSecondaryContainer = Color(0xFFF5E1BE),
    tertiary = Color(0xFFB4D3B4),
    onTertiary = Color(0xFF243E28),
    tertiaryContainer = Color(0xFF324B35),
    onTertiaryContainer = Color(0xFFDCEBDD),
    background = Color(0xFF1C1B21),
    onBackground = Color(0xFFF0E8EB),
    surface = Color(0xFF222128),
    onSurface = Color(0xFFF0E8EB),
    surfaceVariant = Color(0xFF332E38),
    onSurfaceVariant = Color(0xFFD0C3C9),
    surfaceContainerLowest = Color(0xFF17161B),
    surfaceContainerLow = Color(0xFF24232A),
    surfaceContainer = Color(0xFF2A2930),
    surfaceContainerHigh = Color(0xFF312F38),
    surfaceContainerHighest = Color(0xFF3B3842),
    outline = Color(0xFFAC9DA4),
    outlineVariant = Color(0xFF4F444B)
)

private val CellarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun FruchtweinRechnerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) DarkColors else LightColors
    // Die App kann unabhängig von der Systemeinstellung hell oder dunkel sein.
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    if (!view.isInEditMode && window != null) {
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = CellarShapes,
        content = content
    )
}
