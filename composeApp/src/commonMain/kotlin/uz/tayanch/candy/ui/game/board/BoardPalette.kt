package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.graphics.Color
import uz.tayanch.candy.engine.PieceType

/** Three tones of one fruit: highlight, body and shaded edge. */
class FruitColors(val light: Color, val base: Color, val dark: Color)

/**
 * Colours of the board. The six fruits are spread around the colour wheel, and each one also
 * has its own silhouette (see [PieceArt]), so no player has to rely on colour alone.
 */
object BoardPalette {
    private val pomegranate = FruitColors(Color(0xFFFF8A8F), Color(0xFFD7263D), Color(0xFF7E0F22))
    private val grape = FruitColors(Color(0xFFD7A6F2), Color(0xFF8E44AD), Color(0xFF4A1B63))
    private val apricot = FruitColors(Color(0xFFFFD199), Color(0xFFF2922E), Color(0xFFA45110))
    private val lemon = FruitColors(Color(0xFFFFF6B8), Color(0xFFF5CF3A), Color(0xFFB08A0C))
    private val cherry = FruitColors(Color(0xFFFFB3D4), Color(0xFFE0569B), Color(0xFF8C1F57))
    private val plum = FruitColors(Color(0xFFA9C1FF), Color(0xFF4B6CD6), Color(0xFF1F3479))

    fun fruit(type: PieceType): FruitColors = when (type) {
        PieceType.POMEGRANATE -> pomegranate
        PieceType.GRAPE -> grape
        PieceType.APRICOT -> apricot
        PieceType.LEMON -> lemon
        PieceType.CHERRY -> cherry
        PieceType.PLUM -> plum
    }

    val Leaf = Color(0xFF4E9A3C)
    val LeafDark = Color(0xFF2B5E20)
    val Stem = Color(0xFF6B4423)
    val Shadow = Color(0x33000000)
    val Shine = Color(0xA6FFFFFF)
    val Mark = Color(0xF2FFFFFF)
    val MarkOutline = Color(0x8C000000)

    val TileLight = Color(0xFFF8EDD6)
    val TileDark = Color(0xFFEEDDBC)
    val TileFrame = Color(0xFF2C6E68)
    val Selection = Color(0xFFE0A526)

    /** Laid over cells a tutorial step does not need, so the needed ones stand out. */
    val GuideDim = Color(0x99261A10)
    val GuideRing = Color(0xFFFFF4D6)

    val Ice = Color(0xFFBFE9FF)
    val IceEdge = Color(0xFFF2FBFF)
    val Crate = Color(0xFFB7793F)
    val CrateLight = Color(0xFFD69A5E)
    val CrateDark = Color(0xFF6E431D)
    val Nail = Color(0xFF8A8A8A)
    val Chain = Color(0xFFB9BEC4)
    val ChainDark = Color(0xFF4E5359)

    val Beam = Color(0xFFFFE08A)
    val BeamCore = Color(0xFFFFFFFF)
    val Wave = Color(0xFFFFF1C2)
    val Ray = Color(0xFFFFFFFF)
    val RainbowSpark = Color(0xFFFFFFFF)
    val PopupText = Color(0xFFFFFFFF)
    val PopupShadow = Color(0xB3000000)
}
