package uz.tayanch.candy.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/**
 * Visual constants of the UI layer. Gameplay numbers live in the engine's GameConfig;
 * the engine cannot depend on UI units, so layout values are kept here.
 */
object UiConfig {
    /** Keeps content readable on tablets: wider screens get side margins instead of stretched rows. */
    val ContentMaxWidth = 560.dp

    val ScreenPadding = 24.dp
    val ItemSpacing = 12.dp

    /** Minimum touch target height for a settings row (Material guidance). */
    val SettingRowMinHeight = 56.dp

    /** Height of the title row at the top of a screen. */
    val HeaderMinHeight = 56.dp

    // Corner radii of the shape scale, from chips to dialogs.
    val CornerExtraSmall = 6.dp
    val CornerSmall = 10.dp
    val CornerMedium = 16.dp
    val CornerLarge = 24.dp
    val CornerExtraLarge = 32.dp

    /** Buttons are larger than the Material default: they are the main controls of a game. */
    val ButtonMinHeight = 52.dp
    val ButtonContentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
    val ButtonBorderWidth = 2.dp

    /** A pressed button shrinks slightly, as if pushed into the screen. */
    const val ButtonPressedScale = 0.96f
    const val ButtonRestScale = 1f

    val DialogMaxWidth = 420.dp
    val DialogPadding = 24.dp
    val DialogShadowElevation = 12.dp

    /** How long the splash screen stays before the map opens. */
    const val SplashDurationMillis = 1_200L

    /** The plum above the game's name on the splash, as on the app icon and the system splash. */
    val SplashPieceSize = 96.dp

    /** Narrowest level button in the level grid; the grid fits as many columns as it can. */

    /** The game screen keeps a thinner margin: the board should be as large as possible. */
    val GameScreenPadding = 12.dp
    val PanelPadding = 12.dp
    val PanelSpacing = 8.dp

    /** Space between the map's path and the banner, so no stone sits next to an ad. */
    val BannerGap = 16.dp
    val PanelShadowElevation = 4.dp
    val SmallSpacing = 4.dp
    val GoalSpacing = 16.dp
    val GoalIconSize = 28.dp
    val CheckMarkSize = 16.dp
    val PauseIconSize = 20.dp
    val StarBarHeight = 22.dp

    /** Share of the star bar's height taken by the bar itself; the stars use the full height. */
    const val StarBarThickness = 0.42f

    /** Score popups on the board: white digits with a soft dark shadow, in pixels. */
    const val PopupShadowOffset = 2f
    const val PopupShadowBlur = 6f

    /**
     * Largest system font scale for short numbers in fixed shapes and single rows (see
     * withFontScaleAtMost); the rest of the text follows the system setting fully.
     */
    const val MaxFixedTextScale = 1.3f

    /** How often the map's life timer is redrawn. */
    const val ClockTickMillis = 1_000L

    // Garden map: one level stone per row, the path winding left and right.
    val MapRowHeight = 104.dp
    val MapNodeSize = 64.dp
    val MapCurrentNodeSize = 76.dp
    val MapNodeStarSize = 18.dp
    val MapPathWidth = 22.dp
    val MapPathEdgeWidth = 3.dp
    val MapTopBarIconSize = 26.dp
    val MapLockSize = 24.dp
    val MapBadgeSize = 10.dp
    val MapBottomPadding = 48.dp

    /** How far the path swings from the middle, as a share of the half width. */
    const val MapPathSwing = 0.55f

    /** Radians the path turns per level: a full wave every few stones. */
    const val MapPathTurn = 0.9f

    /** Line pieces per row when the curved path is drawn. */
    const val MapPathSegments = 12

    /** Rows above the bottom edge where the current level appears after scrolling. */
    const val MapScrollRowsBelowCurrent = 2

    const val MapPulseMillis = 1_100
    const val MapPulseScale = 1.08f

    // Level start, result and booster parts.
    val DialogIconSize = 36.dp
    val DialogStarSize = 40.dp
    val InlineIconSize = 20.dp
    val BoosterSize = 56.dp
    val BoosterIconSize = 30.dp
    val BoosterBadgeMinSize = 22.dp
    val DailyTileIconSize = 22.dp
    val CardBorderWidth = 2.dp
}
