package uz.tayanch.candy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val GardenColorScheme = lightColorScheme(
    primary = GardenTeal,
    onPrimary = White,
    primaryContainer = GardenTealContainer,
    onPrimaryContainer = OnGardenTealContainer,
    secondary = Saffron,
    onSecondary = OnSaffron,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffron,
    tertiary = Pomegranate,
    onTertiary = White,
    tertiaryContainer = PomegranateContainer,
    onTertiaryContainer = OnPomegranateContainer,
    background = Ivory,
    onBackground = Walnut,
    surface = IvorySurface,
    onSurface = Walnut,
    surfaceVariant = Sand,
    onSurfaceVariant = WalnutMuted,
    outline = Clay,
)

/** The game uses one warm light palette on every device, independent of system dark mode. */
@Composable
fun PlumoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GardenColorScheme,
        typography = PlumoraTypography,
        shapes = PlumoraShapes,
        content = content,
    )
}
