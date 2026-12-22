package uz.tayanch.candy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * Root of every screen: paints the background edge to edge (the theme colour, or [background]
 * when given), keeps content inside the safe area (status bar, notch, home indicator, cutouts)
 * and caps its width on tablets.
 */
@Composable
fun ScreenContainer(
    modifier: Modifier = Modifier,
    contentPadding: Dp = UiConfig.ScreenPadding,
    background: Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(if (background != null) Modifier.background(background) else Modifier),
        color = if (background != null) Color.Transparent else MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = UiConfig.ContentMaxWidth)
                    .fillMaxWidth(),
                content = content,
            )
        }
    }
}
