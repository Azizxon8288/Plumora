package uz.tayanch.candy.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

private val MaterialDefaults = Typography()

/**
 * Material 3 sizes and line heights in the system font, with heavier titles and labels:
 * a game reads at a glance, so headings and buttons carry more weight than in a form app.
 * Body text keeps the default weight for comfortable reading.
 */
internal val PlumoraTypography = Typography(
    displayLarge = MaterialDefaults.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
    displayMedium = MaterialDefaults.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
    displaySmall = MaterialDefaults.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = MaterialDefaults.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = MaterialDefaults.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = MaterialDefaults.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = MaterialDefaults.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = MaterialDefaults.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = MaterialDefaults.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = MaterialDefaults.bodyLarge,
    bodyMedium = MaterialDefaults.bodyMedium,
    bodySmall = MaterialDefaults.bodySmall,
    labelLarge = MaterialDefaults.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = MaterialDefaults.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = MaterialDefaults.labelSmall.copy(fontWeight = FontWeight.SemiBold),
)
