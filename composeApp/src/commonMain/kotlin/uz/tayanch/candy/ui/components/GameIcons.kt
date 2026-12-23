package uz.tayanch.candy.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import uz.tayanch.candy.ui.game.board.starPath
import uz.tayanch.candy.ui.theme.GameIconPalette

/*
 * Small icons of the meta game, drawn in code like the pieces: every shape is built once per
 * size in drawWithCache, so redrawing allocates nothing. Coordinates are shares of the icon's
 * size, so one drawing works at every size.
 */

/** A heart: lives. */
@Composable
fun HeartIcon(modifier: Modifier = Modifier, color: Color = GameIconPalette.Heart) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val heart = heartPath(w, h)
            val shine = Offset(w * HEART_SHINE_X, h * HEART_SHINE_Y)
            onDrawBehind {
                drawPath(heart, color)
                drawCircle(GameIconPalette.Shine, radius = w * SHINE_RADIUS, center = shine)
            }
        },
    )
}

/** A heart split by a crack: a life lost. The crack shows the [crackColor] behind it. */
@Composable
fun BrokenHeartIcon(color: Color, crackColor: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val heart = heartPath(w, h)
            val crack = Path().apply {
                moveTo(w * HALF, h * HEART_DIP)
                CRACK_POINTS.forEach { (x, y) -> lineTo(w * x, h * y) }
            }
            val crackStroke = Stroke(w * CRACK_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                drawPath(heart, color)
                drawPath(crack, crackColor, style = crackStroke)
            }
        },
    )
}

private fun heartPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * HALF, h * HEART_BOTTOM)
    cubicTo(w * HEART_SIDE_LOW, h * HEART_SIDE_LOW_Y, 0f, h * HEART_SIDE_Y, w * HEART_LOBE_X, h * HEART_LOBE_TOP)
    cubicTo(w * HEART_INNER_X, h * HEART_LOBE_INNER_TOP, w * HALF, h * HEART_DIP_HIGH, w * HALF, h * HEART_DIP)
    cubicTo(w * HALF, h * HEART_DIP_HIGH, w * (1 - HEART_INNER_X), h * HEART_LOBE_INNER_TOP, w * (1 - HEART_LOBE_X), h * HEART_LOBE_TOP)
    cubicTo(w, h * HEART_SIDE_Y, w * (1 - HEART_SIDE_LOW), h * HEART_SIDE_LOW_Y, w * HALF, h * HEART_BOTTOM)
    close()
}

/** Two rounded bars: pause. */
@Composable
fun PauseIcon(color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val barWidth = size.width * PAUSE_BAR_SHARE
            val corner = CornerRadius(barWidth / 2)
            val barSize = Size(barWidth, size.height)
            val left = Offset(size.width * PAUSE_BAR_INSET, 0f)
            val right = Offset(size.width * (1 - PAUSE_BAR_INSET) - barWidth, 0f)
            onDrawBehind {
                drawRoundRect(color, left, barSize, corner)
                drawRoundRect(color, right, barSize, corner)
            }
        },
    )
}

/** A tick: done. */
@Composable
fun CheckIcon(color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val check = Path().apply {
                moveTo(size.width * CHECK_START_X, size.height * CHECK_START_Y)
                lineTo(size.width * CHECK_MIDDLE_X, size.height * CHECK_MIDDLE_Y)
                lineTo(size.width * CHECK_END_X, size.height * CHECK_END_Y)
            }
            val stroke = Stroke(size.minDimension * CHECK_STROKE_SHARE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind { drawPath(check, color, style = stroke) }
        },
    )
}

/** A pointed garden archway, the way out: leaving a level. */
@Composable
fun ArchIcon(color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val outer = archPath(w, h, ARCH_SIDE, 0f)
            val inner = archPath(w, h, ARCH_INNER_SIDE, ARCH_INNER_TOP)
            val frame = Stroke(w * ARCH_STROKE, join = StrokeJoin.Round)
            val doorway = color.copy(alpha = ARCH_DOORWAY_ALPHA)
            onDrawBehind {
                drawPath(inner, doorway)
                drawPath(outer, color, style = frame)
            }
        },
    )
}

/** An ogee arch from [side] (share of the width) to the apex at [top] (share of the height). */
private fun archPath(w: Float, h: Float, side: Float, top: Float): Path = Path().apply {
    val shoulder = h * (top + (1 - top) * ARCH_SHOULDER)
    moveTo(w * side, h)
    lineTo(w * side, shoulder)
    cubicTo(w * side, shoulder - h * ARCH_CURVE, w * HALF, h * (top + ARCH_APEX_CURVE), w * HALF, h * top)
    cubicTo(w * HALF, h * (top + ARCH_APEX_CURVE), w * (1 - side), shoulder - h * ARCH_CURVE, w * (1 - side), shoulder)
    lineTo(w * (1 - side), h)
    close()
}

/** A shield with a tick on it: privacy. */
@Composable
fun ShieldIcon(color: Color, markColor: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * HALF, h * SHIELD_TOP)
                cubicTo(w * SHIELD_SHOULDER_X, h * SHIELD_SHOULDER_Y, w * (1 - SHIELD_SIDE), h * SHIELD_SHOULDER_Y, w * (1 - SHIELD_SIDE), h * SHIELD_SHOULDER_Y)
                cubicTo(w * (1 - SHIELD_SIDE), h * SHIELD_WAIST, w * SHIELD_TIP_PULL, h * SHIELD_TIP_CURVE, w * HALF, h * SHIELD_TIP)
                cubicTo(w * (1 - SHIELD_TIP_PULL), h * SHIELD_TIP_CURVE, w * SHIELD_SIDE, h * SHIELD_WAIST, w * SHIELD_SIDE, h * SHIELD_SHOULDER_Y)
                cubicTo(w * SHIELD_SIDE, h * SHIELD_SHOULDER_Y, w * (1 - SHIELD_SHOULDER_X), h * SHIELD_SHOULDER_Y, w * HALF, h * SHIELD_TOP)
                close()
            }
            val tick = Path().apply {
                moveTo(w * SHIELD_TICK_START_X, h * SHIELD_TICK_START_Y)
                lineTo(w * SHIELD_TICK_MIDDLE_X, h * SHIELD_TICK_MIDDLE_Y)
                lineTo(w * SHIELD_TICK_END_X, h * SHIELD_TICK_END_Y)
            }
            val tickStroke = Stroke(w * SHIELD_TICK_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                drawPath(shield, color)
                drawPath(tick, markColor, style = tickStroke)
            }
        },
    )
}

/** A screen with a play sign: a rewarded video. */
@Composable
fun VideoIcon(color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val stroke = w * VIDEO_STROKE
            val screenTop = Offset(stroke / 2, h * VIDEO_SCREEN_TOP + stroke / 2)
            val screenSize = Size(w - stroke, h * (1 - 2 * VIDEO_SCREEN_TOP) - stroke)
            val corner = CornerRadius(w * VIDEO_CORNER)
            val frame = Stroke(stroke)
            val play = Path().apply {
                moveTo(w * VIDEO_PLAY_LEFT, h * VIDEO_PLAY_TOP)
                lineTo(w * VIDEO_PLAY_RIGHT, h * HALF)
                lineTo(w * VIDEO_PLAY_LEFT, h * (1 - VIDEO_PLAY_TOP))
                close()
            }
            onDrawBehind {
                drawRoundRect(color, screenTop, screenSize, corner, style = frame)
                drawPath(play, color)
            }
        },
    )
}

/** A gold coin with a star stamped on it: coins. */
@Composable
fun CoinIcon(modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val radius = size.minDimension / 2
            val center = size.center
            val face = Brush.radialGradient(
                listOf(GameIconPalette.CoinLight, GameIconPalette.Coin),
                center = Offset(center.x - radius * COIN_LIGHT_SHIFT, center.y - radius * COIN_LIGHT_SHIFT),
                radius = radius * 2,
            )
            val rim = Stroke(radius * COIN_RIM)
            val star = starPath(center, radius * COIN_STAR, radius * COIN_STAR * STAR_INNER_SHARE, STAR_CORNERS)
            onDrawBehind {
                drawCircle(face, radius, center)
                drawCircle(GameIconPalette.CoinDark, radius * (1 - COIN_RIM / 2), center, style = rim)
                drawPath(star, GameIconPalette.CoinDark)
            }
        },
    )
}

/** A five-pointed star, gold when [filled]. */
@Composable
fun StarIcon(filled: Boolean, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val radius = size.minDimension / 2
            val star = starPath(size.center, radius, radius * STAR_INNER_SHARE, STAR_CORNERS)
            val outline = Stroke(radius * STAR_OUTLINE, join = StrokeJoin.Round)
            onDrawBehind {
                drawPath(star, if (filled) GameIconPalette.Star else GameIconPalette.StarOff)
                drawPath(star, GameIconPalette.StarOutline, style = outline)
            }
        },
    )
}

/** A padlock: a level not open yet. */
@Composable
fun LockIcon(modifier: Modifier = Modifier, color: Color = GameIconPalette.Lock) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val shackle = Stroke(w * LOCK_SHACKLE, cap = StrokeCap.Round)
            val shackleRect = Rect(w * LOCK_SHACKLE_LEFT, h * LOCK_SHACKLE_TOP, w * (1 - LOCK_SHACKLE_LEFT), h * LOCK_SHACKLE_BOTTOM)
            val bodyTop = Offset(w * LOCK_BODY_LEFT, h * LOCK_BODY_TOP)
            val bodySize = Size(w * (1 - 2 * LOCK_BODY_LEFT), h * (1 - LOCK_BODY_TOP))
            val corner = CornerRadius(w * LOCK_CORNER)
            onDrawBehind {
                drawArc(color, HALF_TURN_DEGREES, HALF_TURN_DEGREES, useCenter = false, topLeft = shackleRect.topLeft, size = shackleRect.size, style = shackle)
                drawRoundRect(color, bodyTop, bodySize, corner)
                drawCircle(GameIconPalette.Shine, radius = w * LOCK_KEYHOLE, center = Offset(w * HALF, h * LOCK_KEYHOLE_Y))
            }
        },
    )
}

/** A wrapped present: the daily reward. */
@Composable
fun GiftIcon(modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val corner = CornerRadius(w * GIFT_CORNER)
            val ribbon = w * GIFT_RIBBON
            val bow = Stroke(w * GIFT_BOW_STROKE, cap = StrokeCap.Round)
            val leftLoop = Rect(w * GIFT_LOOP_LEFT, 0f, w * HALF, h * GIFT_LID_TOP)
            val rightLoop = Rect(w * HALF, 0f, w * (1 - GIFT_LOOP_LEFT), h * GIFT_LID_TOP)
            onDrawBehind {
                drawRoundRect(GameIconPalette.Gift, Offset(w * GIFT_BOX_INSET, h * GIFT_BOX_TOP), Size(w * (1 - 2 * GIFT_BOX_INSET), h * (1 - GIFT_BOX_TOP)), corner)
                drawRoundRect(GameIconPalette.GiftLid, Offset(0f, h * GIFT_LID_TOP), Size(w, h * GIFT_LID_HEIGHT), corner)
                drawRect(GameIconPalette.Ribbon, Offset(w * HALF - ribbon / 2, h * GIFT_LID_TOP), Size(ribbon, h * (1 - GIFT_LID_TOP)))
                drawOval(GameIconPalette.Ribbon, leftLoop.topLeft, leftLoop.size, style = bow)
                drawOval(GameIconPalette.Ribbon, rightLoop.topLeft, rightLoop.size, style = bow)
            }
        },
    )
}

/** A mallet: the hammer booster. */
@Composable
fun HammerIcon(modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val handleTop = Offset(w * HALF - w * HAMMER_HANDLE / 2, h * HAMMER_HEAD_BOTTOM)
            val handleSize = Size(w * HAMMER_HANDLE, h * (1 - HAMMER_HEAD_BOTTOM))
            val headTop = Offset(w * HAMMER_HEAD_LEFT, h * HAMMER_HEAD_TOP)
            val headSize = Size(w * (1 - 2 * HAMMER_HEAD_LEFT), h * (HAMMER_HEAD_BOTTOM - HAMMER_HEAD_TOP))
            val corner = CornerRadius(w * HAMMER_CORNER)
            val band = Size(w * HAMMER_BAND, headSize.height)
            onDrawBehind {
                rotate(HAMMER_TILT_DEGREES) {
                    drawRoundRect(GameIconPalette.Wood, handleTop, handleSize, corner)
                    drawRoundRect(GameIconPalette.Metal, headTop, headSize, corner)
                    drawRect(GameIconPalette.MetalDark, headTop, band)
                    drawRect(GameIconPalette.MetalDark, Offset(headTop.x + headSize.width - band.width, headTop.y), band)
                }
            }
        },
    )
}

/** Two crossing arrows: the shuffle booster. */
@Composable
fun ShuffleIcon(modifier: Modifier = Modifier, color: Color = GameIconPalette.Shuffle) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val stroke = Stroke(w * SHUFFLE_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val down = Path().apply {
                moveTo(w * SHUFFLE_EDGE, h * SHUFFLE_HIGH)
                cubicTo(w * HALF, h * SHUFFLE_HIGH, w * HALF, h * SHUFFLE_LOW, w * SHUFFLE_TIP, h * SHUFFLE_LOW)
            }
            val up = Path().apply {
                moveTo(w * SHUFFLE_EDGE, h * SHUFFLE_LOW)
                cubicTo(w * HALF, h * SHUFFLE_LOW, w * HALF, h * SHUFFLE_HIGH, w * SHUFFLE_TIP, h * SHUFFLE_HIGH)
            }
            val heads = Path().apply {
                for (y in floatArrayOf(SHUFFLE_HIGH, SHUFFLE_LOW)) {
                    moveTo(w * (SHUFFLE_TIP - SHUFFLE_HEAD), h * (y - SHUFFLE_HEAD))
                    lineTo(w * SHUFFLE_TIP, h * y)
                    lineTo(w * (SHUFFLE_TIP - SHUFFLE_HEAD), h * (y + SHUFFLE_HEAD))
                }
            }
            onDrawBehind {
                drawPath(down, color, style = stroke)
                drawPath(up, color, style = stroke)
                drawPath(heads, color, style = stroke)
            }
        },
    )
}

/** A gear: settings. */
@Composable
fun SettingsIcon(modifier: Modifier = Modifier, color: Color = GameIconPalette.Gear) {
    Spacer(
        modifier.drawWithCache {
            val radius = size.minDimension / 2
            val center = size.center
            val tooth = Size(radius * GEAR_TOOTH_WIDTH, radius * GEAR_TOOTH_LENGTH)
            val toothTop = Offset(center.x - tooth.width / 2, center.y - radius)
            val corner = CornerRadius(tooth.width * GEAR_TOOTH_ROUNDING)
            val turn = FULL_TURN_DEGREES / GEAR_TEETH
            onDrawBehind {
                for (index in 0 until GEAR_TEETH) {
                    rotate(index * turn, center) { drawRoundRect(color, toothTop, tooth, corner) }
                }
                drawCircle(color, radius * GEAR_BODY, center)
                drawCircle(GameIconPalette.GearHole, radius * GEAR_HOLE, center)
            }
        },
    )
}

private const val HALF = 0.5f
private const val FULL_TURN_DEGREES = 360f
private const val GEAR_TEETH = 8
private const val GEAR_TOOTH_WIDTH = 0.36f
private const val GEAR_TOOTH_LENGTH = 0.5f
private const val GEAR_TOOTH_ROUNDING = 0.3f
private const val GEAR_BODY = 0.72f
private const val GEAR_HOLE = 0.3f
private const val HALF_TURN_DEGREES = 180f
private const val STAR_CORNERS = 5
private const val STAR_INNER_SHARE = 0.45f
private const val STAR_OUTLINE = 0.1f
private const val SHINE_RADIUS = 0.08f

private const val HEART_BOTTOM = 0.92f
private const val HEART_SIDE_LOW = 0.2f
private const val HEART_SIDE_LOW_Y = 0.72f
private const val HEART_SIDE_Y = 0.42f
private const val HEART_LOBE_X = 0.27f
private const val HEART_LOBE_TOP = 0.1f
private const val HEART_INNER_X = 0.42f
private const val HEART_LOBE_INNER_TOP = 0.1f
private const val HEART_DIP_HIGH = 0.18f
private const val HEART_DIP = 0.28f
private const val HEART_SHINE_X = 0.3f
private const val HEART_SHINE_Y = 0.3f

private const val CRACK_STROKE = 0.08f
private val CRACK_POINTS = listOf(0.42f to 0.46f, 0.56f to 0.6f, 0.45f to 0.74f, 0.5f to 0.9f)

private const val PAUSE_BAR_SHARE = 0.28f
private const val PAUSE_BAR_INSET = 0.12f

private const val CHECK_STROKE_SHARE = 0.16f
private const val CHECK_START_X = 0.15f
private const val CHECK_START_Y = 0.55f
private const val CHECK_MIDDLE_X = 0.42f
private const val CHECK_MIDDLE_Y = 0.8f
private const val CHECK_END_X = 0.88f
private const val CHECK_END_Y = 0.22f

private const val ARCH_SIDE = 0.16f
private const val ARCH_INNER_SIDE = 0.32f
private const val ARCH_INNER_TOP = 0.3f
private const val ARCH_SHOULDER = 0.42f
private const val ARCH_CURVE = 0.2f
private const val ARCH_APEX_CURVE = 0.14f
private const val ARCH_STROKE = 0.1f
private const val ARCH_DOORWAY_ALPHA = 0.55f

private const val SHIELD_TOP = 0.04f
private const val SHIELD_SIDE = 0.12f
private const val SHIELD_SHOULDER_X = 0.72f
private const val SHIELD_SHOULDER_Y = 0.18f
private const val SHIELD_WAIST = 0.58f
private const val SHIELD_TIP_PULL = 0.66f
private const val SHIELD_TIP_CURVE = 0.84f
private const val SHIELD_TIP = 0.97f
private const val SHIELD_TICK_STROKE = 0.1f
private const val SHIELD_TICK_START_X = 0.32f
private const val SHIELD_TICK_START_Y = 0.5f
private const val SHIELD_TICK_MIDDLE_X = 0.46f
private const val SHIELD_TICK_MIDDLE_Y = 0.64f
private const val SHIELD_TICK_END_X = 0.7f
private const val SHIELD_TICK_END_Y = 0.36f

private const val VIDEO_STROKE = 0.1f
private const val VIDEO_SCREEN_TOP = 0.14f
private const val VIDEO_CORNER = 0.16f
private const val VIDEO_PLAY_LEFT = 0.4f
private const val VIDEO_PLAY_RIGHT = 0.68f
private const val VIDEO_PLAY_TOP = 0.34f

private const val COIN_LIGHT_SHIFT = 0.35f
private const val COIN_RIM = 0.14f
private const val COIN_STAR = 0.5f

private const val LOCK_SHACKLE = 0.13f
private const val LOCK_SHACKLE_LEFT = 0.27f
private const val LOCK_SHACKLE_TOP = 0.06f
private const val LOCK_SHACKLE_BOTTOM = 0.66f
private const val LOCK_BODY_LEFT = 0.14f
private const val LOCK_BODY_TOP = 0.42f
private const val LOCK_CORNER = 0.12f
private const val LOCK_KEYHOLE = 0.08f
private const val LOCK_KEYHOLE_Y = 0.7f

private const val GIFT_CORNER = 0.08f
private const val GIFT_RIBBON = 0.16f
private const val GIFT_BOW_STROKE = 0.09f
private const val GIFT_LOOP_LEFT = 0.2f
private const val GIFT_BOX_INSET = 0.08f
private const val GIFT_BOX_TOP = 0.5f
private const val GIFT_LID_TOP = 0.3f
private const val GIFT_LID_HEIGHT = 0.24f

private const val HAMMER_HANDLE = 0.14f
private const val HAMMER_HEAD_TOP = 0.08f
private const val HAMMER_HEAD_BOTTOM = 0.4f
private const val HAMMER_HEAD_LEFT = 0.12f
private const val HAMMER_CORNER = 0.06f
private const val HAMMER_BAND = 0.1f
private const val HAMMER_TILT_DEGREES = -30f

private const val SHUFFLE_STROKE = 0.1f
private const val SHUFFLE_EDGE = 0.1f
private const val SHUFFLE_TIP = 0.88f
private const val SHUFFLE_HIGH = 0.28f
private const val SHUFFLE_LOW = 0.72f
private const val SHUFFLE_HEAD = 0.13f
