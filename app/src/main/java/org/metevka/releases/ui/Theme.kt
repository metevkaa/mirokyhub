package org.metevka.releases.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Material You на Android 12+, запасная розово-сливовая схема на более старых версиях. */
private val LightFallback = lightColorScheme(
    primary = Color(0xFF79536A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD8EA),
    onPrimaryContainer = Color(0xFF2F1124),
    inversePrimary = Color(0xFFE9B9D2),
    secondary = Color(0xFF6E5762),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7D9E6),
    onSecondaryContainer = Color(0xFF27161F),
    tertiary = Color(0xFF7C5635),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC2),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF8F8),
    onBackground = Color(0xFF211A1D),
    surface = Color(0xFFFFF8F8),
    onSurface = Color(0xFF211A1D),
    surfaceVariant = Color(0xFFF0DEE4),
    onSurfaceVariant = Color(0xFF504348),
    inverseSurface = Color(0xFF372E32),
    inverseOnSurface = Color(0xFFFCEDF1),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF82737A),
    outlineVariant = Color(0xFFD4C2C8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F8),
    surfaceDim = Color(0xFFE2D7DA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF1F4),
    surfaceContainer = Color(0xFFF6EBEE),
    surfaceContainerHigh = Color(0xFFF0E5E9),
    surfaceContainerHighest = Color(0xFFEADFE3),
)

private val DarkFallback = darkColorScheme(
    primary = Color(0xFFE9B9D2),
    onPrimary = Color(0xFF452739),
    primaryContainer = Color(0xFF5E3D50),
    onPrimaryContainer = Color(0xFFFFD8EA),
    inversePrimary = Color(0xFF79536A),
    secondary = Color(0xFFDCC0CC),
    onSecondary = Color(0xFF3F2C35),
    secondaryContainer = Color(0xFF57414C),
    onSecondaryContainer = Color(0xFFF7D9E6),
    tertiary = Color(0xFFEFBD94),
    onTertiary = Color(0xFF48290D),
    tertiaryContainer = Color(0xFF623F21),
    onTertiaryContainer = Color(0xFFFFDCC2),
    background = Color(0xFF191114),
    onBackground = Color(0xFFEDE0E4),
    surface = Color(0xFF191114),
    onSurface = Color(0xFFEDE0E4),
    surfaceVariant = Color(0xFF504348),
    onSurfaceVariant = Color(0xFFD4C2C8),
    inverseSurface = Color(0xFFEDE0E4),
    inverseOnSurface = Color(0xFF372E32),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF9D8C93),
    outlineVariant = Color(0xFF504348),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF40373A),
    surfaceDim = Color(0xFF191114),
    surfaceContainerLowest = Color(0xFF130C0E),
    surfaceContainerLow = Color(0xFF211A1D),
    surfaceContainer = Color(0xFF251E21),
    surfaceContainerHigh = Color(0xFF30282B),
    surfaceContainerHighest = Color(0xFF3B3236),
)

@Composable
fun ReleasesTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    // Палитра из обоев не пересчитывается на каждую смену состояния интерфейса.
    val scheme: ColorScheme = remember(dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (dark) DarkFallback else LightFallback
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun Color.toHex(): String = String.format(Locale.US, "#%06X", toArgb() and 0xFFFFFF)
