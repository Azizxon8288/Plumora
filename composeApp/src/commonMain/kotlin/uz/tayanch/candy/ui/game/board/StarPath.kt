package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A star with [corners] points around [center], its first point straight up. */
internal fun starPath(center: Offset, outerRadius: Float, innerRadius: Float, corners: Int): Path = Path().apply {
    for (corner in 0 until corners * 2) {
        val radius = if (corner % 2 == 0) outerRadius else innerRadius
        val angle = corner * PI / corners - PI / 2
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (corner == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
