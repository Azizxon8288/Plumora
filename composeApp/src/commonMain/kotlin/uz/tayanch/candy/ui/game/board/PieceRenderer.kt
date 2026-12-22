package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Special

/**
 * Draws one piece into a square. The board only talks to this interface, so the code-drawn
 * pieces can later be replaced by PNG or WebP images without touching the board.
 * Implementations must not allocate on a frame where the size did not change.
 */
interface PieceRenderer {
    fun DrawScope.drawPiece(type: PieceType, special: Special, topLeft: Offset, sizePx: Int, alpha: Float)
}

/** [PieceArt] painted once per size into bitmaps; drawing a piece is then a single image copy. */
class VectorPieceRenderer : PieceRenderer {
    private val cache = SpriteCache(PieceType.entries.size * SPECIAL_COUNT) { key ->
        with(PieceArt) { drawPiece(PieceType.entries[key / SPECIAL_COUNT], Special.entries[key % SPECIAL_COUNT]) }
    }

    override fun DrawScope.drawPiece(type: PieceType, special: Special, topLeft: Offset, sizePx: Int, alpha: Float) {
        drawImage(cache.image(type.ordinal * SPECIAL_COUNT + special.ordinal, sizePx), topLeft, alpha)
    }

    private companion object {
        val SPECIAL_COUNT = Special.entries.size
    }
}

/** Ice, crates and chains from [BlockerArt], cached the same way as the pieces. */
class BlockerRenderer {
    private val cache = SpriteCache(KEY_COUNT) { key ->
        with(BlockerArt) {
            when (key) {
                CHAIN_KEY -> drawChain()
                in CRATE_KEYS -> drawCrate(layers = key - CRATE_KEYS.first + 1)
                else -> drawIce(layers = key - ICE_KEYS.first + 1)
            }
        }
    }

    fun DrawScope.drawIce(layers: Int, topLeft: Offset, sizePx: Int) {
        drawImage(cache.image(ICE_KEYS.first + layers - 1, sizePx), topLeft)
    }

    fun DrawScope.drawCrate(layers: Int, topLeft: Offset, sizePx: Int) {
        drawImage(cache.image(CRATE_KEYS.first + layers - 1, sizePx), topLeft)
    }

    fun DrawScope.drawChain(topLeft: Offset, sizePx: Int) {
        drawImage(cache.image(CHAIN_KEY, sizePx), topLeft)
    }

    private companion object {
        val ICE_KEYS = 0 until GameConfig.MAX_ICE_LAYERS
        val CRATE_KEYS = ICE_KEYS.last + 1..ICE_KEYS.last + GameConfig.MAX_CRATE_LAYERS
        val CHAIN_KEY = CRATE_KEYS.last + 1
        val KEY_COUNT = CHAIN_KEY + 1
    }
}

/**
 * Square bitmaps painted on first use and kept per pixel size. A few sizes are kept at once
 * (board cells and panel icons), so drawing at a known size never allocates.
 */
internal class SpriteCache(
    private val keyCount: Int,
    private val paint: DrawScope.(key: Int) -> Unit,
) {
    private val sizes = IntArray(KEPT_SIZES) { NO_SIZE }
    private val images = Array(KEPT_SIZES) { arrayOfNulls<ImageBitmap>(keyCount) }
    private val drawScope = CanvasDrawScope()
    private var nextSlot = 0

    fun image(key: Int, sizePx: Int): ImageBitmap {
        var slot = sizes.indexOf(sizePx)
        if (slot < 0) {
            slot = nextSlot
            nextSlot = (nextSlot + 1) % KEPT_SIZES
            sizes[slot] = sizePx
            images[slot].fill(null)
        }
        return images[slot][key] ?: paintImage(key, sizePx).also { images[slot][key] = it }
    }

    private fun paintImage(key: Int, sizePx: Int): ImageBitmap {
        val side = sizePx.coerceAtLeast(MIN_SIZE_PX)
        val image = ImageBitmap(side, side)
        drawScope.draw(PIXEL_DENSITY, LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), side.toFloat())) {
            paint(key)
        }
        return image
    }

    private companion object {
        const val KEPT_SIZES = 3
        const val NO_SIZE = -1
        const val MIN_SIZE_PX = 1

        /** The art is measured in pixels of the image, so density does not matter. */
        val PIXEL_DENSITY = Density(1f)
    }
}
