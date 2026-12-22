package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import uz.tayanch.candy.engine.Blocker
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.PlacedPiece
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Special
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Short-lived visuals on top of the board: particle bursts, rocket beams, bomb waves, rainbow
 * rays, flying score and a light screen shake. They only decorate what the scene shows and
 * never change it. Every object comes from a fixed pool, so frames do not allocate; when a
 * pool is full, the new effect is skipped. With [reduceEffects] there are no particles and
 * no shake.
 */
class BoardEffects(
    private val rows: Int,
    private val columns: Int,
    private val textMeasurer: TextMeasurer,
    private val popupStyle: TextStyle,
) : SceneEffects {

    var reduceEffects: Boolean = false

    /** Current shake offset, in cells. */
    var shakeX: Float = 0f
        private set
    var shakeY: Float = 0f
        private set

    private val particles = Array(BoardConfig.PARTICLE_POOL_SIZE) { Particle() }
    private val flashes = Array(BoardConfig.FLASH_POOL_SIZE) { Flash(rows * columns) }
    private val popups = Array(BoardConfig.POPUP_POOL_SIZE) { Popup() }
    private var activeCount = 0
    private var shakeAge = BoardConfig.SHAKE_MILLIS
    private var waveStroke = Stroke()
    private var waveStrokeCell = 0f

    /** True while anything is still moving, so the board keeps asking for frames. */
    val isActive: Boolean get() = activeCount > 0 || shakeAge < BoardConfig.SHAKE_MILLIS

    override fun pieceCleared(type: PieceType, special: Special, row: Int, column: Int, delayMillis: Float) {
        if (reduceEffects) return
        val color = if (special == Special.RAINBOW) BoardPalette.RainbowSpark else BoardPalette.fruit(type).base
        burst(row, column, color, BoardConfig.PARTICLES_PER_PIECE, delayMillis)
    }

    override fun blockerHit(blocker: Blocker, row: Int, column: Int, layersLeft: Int) {
        if (reduceEffects) return
        val color = when (blocker) {
            Blocker.ICE -> BoardPalette.Ice
            Blocker.CRATE -> BoardPalette.Crate
            Blocker.CHAIN -> BoardPalette.Chain
        }
        burst(row, column, color, BoardConfig.PARTICLES_PER_BLOCKER, delayMillis = 0f)
    }

    override fun specialActivated(special: PlacedPiece, partner: PlacedPiece?, cleared: List<PlacedPiece>) {
        val origin = special.position
        val kind = special.piece.special
        val partnerKind = partner?.piece?.special
        if (partnerKind != null) startShake()
        when {
            kind == Special.RAINBOW || partnerKind == Special.RAINBOW -> {
                addRays(origin, cleared)
                if (kind == Special.RAINBOW && partnerKind == Special.RAINBOW) addWave(origin, max(rows, columns))
            }
            partnerKind == null -> when (kind) {
                Special.ROCKET_H -> addBeam(origin, FlashKind.BEAM_ROW, halfWidth = 0)
                Special.ROCKET_V -> addBeam(origin, FlashKind.BEAM_COLUMN, halfWidth = 0)
                Special.BOMB -> addWave(origin, GameConfig.BOMB_RADIUS)
                Special.NONE, Special.RAINBOW -> Unit
            }
            kind == Special.BOMB && partnerKind == Special.BOMB -> addWave(origin, GameConfig.BOMB_PAIR_RADIUS)
            kind == Special.BOMB || partnerKind == Special.BOMB -> addCross(origin, GameConfig.ROCKET_BOMB_HALF_WIDTH)
            else -> addCross(origin, GameConfig.ROCKET_PAIR_HALF_WIDTH)
        }
    }

    override fun hammerHit(row: Int, column: Int) {
        addWave(Position(row, column), radius = 0)
        startShake()
    }

    override fun scoreAdded(points: Int, row: Int, column: Int) {
        val popup = popups.firstOrNull { !it.isActive } ?: return
        // A sign and digits only, so the popup needs no translation.
        popup.layout = textMeasurer.measure("+$points", popupStyle)
        popup.row = row
        popup.column = column
        popup.age = 0f
        popup.isActive = true
        activeCount++
    }

    /** Advances every effect by [deltaMillis]. */
    fun update(deltaMillis: Float) {
        val seconds = deltaMillis / MILLIS_PER_SECOND
        for (particle in particles) {
            if (!particle.isActive) continue
            particle.age += deltaMillis
            if (particle.age >= particle.life) {
                particle.isActive = false
                activeCount--
            } else if (particle.age >= 0f) {
                particle.velocityY += BoardConfig.PARTICLE_GRAVITY_CELLS * seconds
                particle.x += particle.velocityX * seconds
                particle.y += particle.velocityY * seconds
            }
        }
        for (flash in flashes) {
            if (!flash.isActive) continue
            flash.age += deltaMillis
            if (flash.age >= flash.duration) {
                flash.isActive = false
                activeCount--
            }
        }
        for (popup in popups) {
            if (!popup.isActive) continue
            popup.age += deltaMillis
            if (popup.age >= BoardConfig.POPUP_MILLIS) {
                popup.isActive = false
                popup.layout = null
                activeCount--
            }
        }
        updateShake(deltaMillis)
    }

    /** Draws the effects for a board whose cells are [cell] pixels wide. */
    fun DrawScope.drawEffects(cell: Float) {
        for (flash in flashes) {
            if (flash.isActive) drawFlash(flash, cell)
        }
        for (particle in particles) {
            if (!particle.isActive || particle.age < 0f) continue
            drawCircle(
                color = particle.color,
                radius = particle.radius * cell,
                center = Offset(particle.x * cell, particle.y * cell),
                alpha = 1f - particle.age / particle.life,
            )
        }
        for (popup in popups) {
            val layout = popup.layout
            if (!popup.isActive || layout == null) continue
            val progress = popup.age / BoardConfig.POPUP_MILLIS
            val centerX = (popup.column + CENTER) * cell
            val centerY = (popup.row + CENTER - progress * BoardConfig.POPUP_RISE_CELLS) * cell
            drawText(
                layout,
                topLeft = Offset(centerX - layout.size.width / 2f, centerY - layout.size.height / 2f),
                alpha = 1f - progress * progress,
            )
        }
    }

    private fun DrawScope.drawFlash(flash: Flash, cell: Float) {
        val progress = flash.age / flash.duration
        val fade = 1f - progress
        val reach = 1f - (1f - progress) * (1f - progress)
        val originX = (flash.column + CENTER) * cell
        val originY = (flash.row + CENTER) * cell
        when (flash.kind) {
            FlashKind.BEAM_ROW -> for (row in flash.row - flash.halfWidth..flash.row + flash.halfWidth) {
                if (row !in 0 until rows) continue
                val left = max(0f, originX - reach * size.width)
                val right = min(size.width, originX + reach * size.width)
                drawBand((row + CENTER) * cell, left, right, cell, fade, horizontal = true)
            }
            FlashKind.BEAM_COLUMN -> for (column in flash.column - flash.halfWidth..flash.column + flash.halfWidth) {
                if (column !in 0 until columns) continue
                val top = max(0f, originY - reach * size.height)
                val bottom = min(size.height, originY + reach * size.height)
                drawBand((column + CENTER) * cell, top, bottom, cell, fade, horizontal = false)
            }
            FlashKind.WAVE -> {
                if (waveStrokeCell != cell) {
                    waveStroke = Stroke(cell * BoardConfig.WAVE_STROKE)
                    waveStrokeCell = cell
                }
                drawCircle(
                    color = BoardPalette.Wave,
                    radius = reach * (flash.halfWidth + CENTER) * cell * SQRT_TWO,
                    center = Offset(originX, originY),
                    alpha = fade,
                    style = waveStroke,
                )
            }
            FlashKind.RAYS -> for (index in 0 until flash.targetCount) {
                val target = flash.targets[index]
                val targetX = (target % columns + CENTER) * cell
                val targetY = (target / columns + CENTER) * cell
                drawLine(
                    color = BoardPalette.Ray,
                    start = Offset(originX, originY),
                    end = Offset(lerp(originX, targetX, reach), lerp(originY, targetY, reach)),
                    strokeWidth = cell * BoardConfig.RAY_WIDTH,
                    cap = StrokeCap.Round,
                    alpha = fade,
                )
            }
        }
    }

    /** A rocket beam along one row ([horizontal]) or column, from [from] to [to] along it. */
    private fun DrawScope.drawBand(center: Float, from: Float, to: Float, cell: Float, alpha: Float, horizontal: Boolean) {
        val thickness = cell * BoardConfig.BEAM_THICKNESS
        val core = cell * BoardConfig.BEAM_CORE_THICKNESS
        if (horizontal) {
            drawRect(BoardPalette.Beam, Offset(from, center - thickness / 2), Size(to - from, thickness), alpha)
            drawRect(BoardPalette.BeamCore, Offset(from, center - core / 2), Size(to - from, core), alpha)
        } else {
            drawRect(BoardPalette.Beam, Offset(center - thickness / 2, from), Size(thickness, to - from), alpha)
            drawRect(BoardPalette.BeamCore, Offset(center - core / 2, from), Size(core, to - from), alpha)
        }
    }

    private fun burst(row: Int, column: Int, color: Color, count: Int, delayMillis: Float) {
        repeat(count) {
            val particle = particles.firstOrNull { !it.isActive } ?: return
            val angle = Random.nextFloat() * FULL_TURN
            val speed = randomBetween(BoardConfig.PARTICLE_MIN_SPEED_CELLS, BoardConfig.PARTICLE_MAX_SPEED_CELLS)
            particle.x = column + CENTER
            particle.y = row + CENTER
            particle.velocityX = cos(angle) * speed
            particle.velocityY = sin(angle) * speed
            particle.radius = randomBetween(BoardConfig.PARTICLE_MIN_RADIUS, BoardConfig.PARTICLE_MAX_RADIUS)
            particle.color = color
            particle.life = BoardConfig.PARTICLE_LIFE_MILLIS
            particle.age = -delayMillis
            particle.isActive = true
            activeCount++
        }
    }

    private fun addCross(origin: Position, halfWidth: Int) {
        addBeam(origin, FlashKind.BEAM_ROW, halfWidth)
        addBeam(origin, FlashKind.BEAM_COLUMN, halfWidth)
    }

    private fun addBeam(origin: Position, kind: FlashKind, halfWidth: Int) {
        val flash = startFlash(origin, kind, BoardConfig.BEAM_MILLIS) ?: return
        flash.halfWidth = halfWidth
    }

    private fun addWave(origin: Position, radius: Int) {
        val flash = startFlash(origin, FlashKind.WAVE, BoardConfig.WAVE_MILLIS) ?: return
        flash.halfWidth = radius
    }

    private fun addRays(origin: Position, cleared: List<PlacedPiece>) {
        val flash = startFlash(origin, FlashKind.RAYS, BoardConfig.RAY_MILLIS) ?: return
        for (piece in cleared) {
            if (flash.targetCount == flash.targets.size) break
            flash.targets[flash.targetCount++] = piece.position.row * columns + piece.position.column
        }
    }

    private fun startFlash(origin: Position, kind: FlashKind, duration: Float): Flash? {
        val flash = flashes.firstOrNull { !it.isActive } ?: return null
        flash.kind = kind
        flash.row = origin.row
        flash.column = origin.column
        flash.halfWidth = 0
        flash.targetCount = 0
        flash.age = 0f
        flash.duration = duration
        flash.isActive = true
        activeCount++
        return flash
    }

    private fun startShake() {
        if (!reduceEffects) shakeAge = 0f
    }

    private fun updateShake(deltaMillis: Float) {
        if (shakeAge >= BoardConfig.SHAKE_MILLIS) {
            shakeX = 0f
            shakeY = 0f
            return
        }
        shakeAge = min(BoardConfig.SHAKE_MILLIS, shakeAge + deltaMillis)
        val strength = BoardConfig.SHAKE_AMPLITUDE_CELLS * (1f - shakeAge / BoardConfig.SHAKE_MILLIS)
        val seconds = shakeAge / MILLIS_PER_SECOND
        shakeX = strength * sin(FULL_TURN * BoardConfig.SHAKE_FREQUENCY_X_HZ * seconds)
        shakeY = strength * sin(FULL_TURN * BoardConfig.SHAKE_FREQUENCY_Y_HZ * seconds)
    }

    private fun randomBetween(from: Float, to: Float): Float = from + Random.nextFloat() * (to - from)

    private class Particle {
        var isActive = false
        var x = 0f
        var y = 0f
        var velocityX = 0f
        var velocityY = 0f
        var radius = 0f
        var color = Color.Unspecified
        var age = 0f
        var life = 0f
    }

    private enum class FlashKind { BEAM_ROW, BEAM_COLUMN, WAVE, RAYS }

    private class Flash(maxTargets: Int) {
        var isActive = false
        var kind = FlashKind.WAVE
        var row = 0
        var column = 0

        /** Extra rows or columns on each side of a beam; the radius of a wave, in cells. */
        var halfWidth = 0
        val targets = IntArray(maxTargets)
        var targetCount = 0
        var age = 0f
        var duration = 0f
    }

    private class Popup {
        var isActive = false
        var layout: TextLayoutResult? = null
        var row = 0
        var column = 0
        var age = 0f
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000f
        const val CENTER = 0.5f
        val FULL_TURN = (2 * PI).toFloat()
        val SQRT_TWO = sqrt(2f)
    }
}
