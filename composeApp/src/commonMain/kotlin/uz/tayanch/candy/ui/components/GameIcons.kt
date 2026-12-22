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
            val heart = Path().apply {
                moveTo(w * HALF, h * HEART_BOTTOM)
                cubicTo(w * HEART_SIDE_LOW, h * HEART_SIDE_LOW_Y, 0f, h * HEART_SIDE_Y, w * HEART_LOBE_X, h * HEART_LOBE_TOP)
                cubicTo(w * HEART_INNER_X, h * HEART_LOBE_INNER_TOP, w * HALF, h * HEART_DIP_HIGH, w * HALF, h * HEART_DIP)
                cubicTo(w * HALF, h * HEART_DIP_HIGH, w * (1 - HEART_INNER_X), h * HEART_LOBE_INNER_TOP, w * (1 - HEART_LOBE_X), h * HEART_LOBE_TOP)
                cubicTo(w, h * HEART_SIDE_Y, w * (1 - HEART_SIDE_LOW), h * HEART_SIDE_LOW_Y, w * HALF, h * HEART_BOTTOM)
                close()
            }
            val shine = Offset(w * HEART_SHINE_X, h * HEART_SHINE_Y)
            onDrawBehind {
                drawPath(heart, color)
                drawCircle(GameIconPalette.Shine, radius = w * SHINE_RADIUS, center = shine)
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
