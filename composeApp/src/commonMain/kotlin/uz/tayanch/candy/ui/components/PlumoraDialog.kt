package uz.tayanch.candy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import uz.tayanch.candy.ui.game.board.starPath
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The glaze of a dialog's medallion: it tells at a glance what kind of news the dialog brings. */
enum class DialogTone {
    /** Teal: neutral and good news. */
    Garden,

    /** Gold: gifts and rewards. */
    Saffron,

    /** Red: a loss or a cost. */
    Pomegranate,

    /** Ivory: a picture in its own colours, such as a piece or a booster. */
    Ivory,
}

/**
 * The game's dialog: a parchment card in a gold double frame with girih corners, the title over
 * a girih line, a body that scrolls when it does not fit, and the buttons below it, the main one
 * first. With an [emblem] a medallion in the [tone]'s glaze sits on the card's top edge; with
 * [celebrate] gold rays turn slowly behind it. The card grows in with a soft bounce.
 */
@Composable
fun PlumoraDialog(
    title: String,
    message: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null,
    onDismissClick: () -> Unit = onDismiss,
    confirmEnabled: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    tone: DialogTone = DialogTone.Garden,
    celebrate: Boolean = false,
    emblem: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = dismissOnOutsideTap, usePlatformDefaultWidth = false),
    ) {
        val appear = remember { Animatable(0f) }
        LaunchedEffect(appear) {
            appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
        val headerHeight = when {
            emblem == null -> 0.dp
            celebrate -> UiConfig.DialogRaysSize
            else -> UiConfig.DialogMedallionSize
        }
        Box(
            modifier = Modifier
                .padding(UiConfig.DialogScreenMargin)
                .widthIn(max = UiConfig.DialogMaxWidth)
                .fillMaxWidth()
                .graphicsLayer {
                    val progress = appear.value
                    alpha = progress.coerceIn(0f, 1f)
                    val scale = UiConfig.DialogEnterScale + (1f - UiConfig.DialogEnterScale) * progress
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            if (emblem != null && celebrate) SunRays(Modifier.size(UiConfig.DialogRaysSize))
            DialogCard(Modifier.padding(top = headerHeight / 2)) {
                Column(
                    modifier = Modifier.padding(
                        start = UiConfig.DialogPadding,
                        end = UiConfig.DialogPadding,
                        bottom = UiConfig.DialogPadding,
                        top = if (emblem != null) UiConfig.DialogMedallionSize / 2 + UiConfig.ItemSpacing else UiConfig.DialogPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { heading() },
                        )
                        OrnamentDivider()
                        if (message != null) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        content?.invoke(this)
                    }
                    Column(
                        modifier = Modifier.padding(top = UiConfig.SmallSpacing),
                        verticalArrangement = Arrangement.spacedBy(UiConfig.DialogButtonSpacing),
                    ) {
                        PlumoraButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (dismissText != null) {
                            PlumoraButton(
                                text = dismissText,
                                onClick = onDismissClick,
                                style = PlumoraButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            if (emblem != null) {
                Medallion(
                    tone = tone,
                    modifier = Modifier.padding(top = (headerHeight - UiConfig.DialogMedallionSize) / 2),
                    emblem = emblem,
                )
            }
        }
    }
}

/** The parchment card: a warm gradient in a gold frame, a thin inner frame and girih corners. */
@Composable
private fun DialogCard(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(UiConfig.DialogShadowElevation, MaterialTheme.shapes.extraLarge)
            .drawWithCache {
                val radius = UiConfig.CornerExtraLarge.toPx()
                val fill = Brush.verticalGradient(listOf(DialogPalette.CardTop, DialogPalette.CardBottom))
                val frameWidth = UiConfig.DialogFrameWidth.toPx()
                val frame = Brush.linearGradient(
                    listOf(DialogPalette.FrameLight, DialogPalette.FrameDark, DialogPalette.FrameLight),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val frameStroke = Stroke(frameWidth)
                val frameTopLeft = Offset(frameWidth / 2, frameWidth / 2)
                val frameSize = Size(size.width - frameWidth, size.height - frameWidth)
                val inset = UiConfig.DialogInnerFrameInset.toPx()
                val innerStroke = Stroke(UiConfig.DialogInnerFrameWidth.toPx())
                val innerRadius = radius - inset
                val innerSize = Size(size.width - 2 * inset, size.height - 2 * inset)
                // Each ornament sits inside a rounded corner of the inner frame.
                val reach = inset + innerRadius * CORNER_ORNAMENT_REACH
                val ornament = UiConfig.DialogCornerOrnamentSize.toPx()
                val ornaments = Path().apply {
                    listOf(
                        Offset(reach, reach),
                        Offset(size.width - reach, reach),
                        Offset(reach, size.height - reach),
                        Offset(size.width - reach, size.height - reach),
                    ).forEach { center ->
                        addPath(starPath(center, ornament, ornament * CORNER_ORNAMENT_INNER, CORNER_ORNAMENT_POINTS))
                    }
                }
                onDrawBehind {
                    drawRoundRect(fill, cornerRadius = CornerRadius(radius))
                    drawRoundRect(frame, frameTopLeft, frameSize, CornerRadius(radius - frameWidth / 2), style = frameStroke)
                    drawRoundRect(
                        DialogPalette.InnerFrame,
                        Offset(inset, inset),
                        innerSize,
                        CornerRadius(innerRadius),
                        style = innerStroke,
                    )
                    drawPath(ornaments, DialogPalette.Ornament)
                }
            },
    ) {
        content()
    }
}

/** A gold ring with studs around a glazed disc that holds the [emblem]. */
@Composable
private fun Medallion(tone: DialogTone, modifier: Modifier, emblem: @Composable () -> Unit) {
    val (light, dark) = when (tone) {
        DialogTone.Garden -> DialogPalette.GardenLight to DialogPalette.GardenDark
        DialogTone.Saffron -> DialogPalette.SaffronLight to DialogPalette.SaffronDark
        DialogTone.Pomegranate -> DialogPalette.PomegranateLight to DialogPalette.PomegranateDark
        DialogTone.Ivory -> DialogPalette.IvoryLight to DialogPalette.IvoryDark
    }
    Box(
        modifier = modifier
            .size(UiConfig.DialogMedallionSize)
            .shadow(UiConfig.DialogMedallionElevation, CircleShape)
            .drawWithCache {
                val radius = size.minDimension / 2
                val center = size.center
                val ring = UiConfig.DialogMedallionRing.toPx()
                val gold = Brush.linearGradient(
                    listOf(DialogPalette.FrameLight, DialogPalette.FrameDark),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val discRadius = radius - ring
                val glaze = Brush.radialGradient(
                    listOf(light, dark),
                    center = Offset(center.x - discRadius * GLAZE_LIGHT_SHIFT, center.y - discRadius * GLAZE_LIGHT_SHIFT),
                    radius = discRadius * 2,
                )
                val studRadius = ring * STUD_SHARE
                val studOrbit = radius - ring / 2
                val studs = List(MEDALLION_STUDS) { index ->
                    val angle = index * FULL_TURN_RADIANS / MEDALLION_STUDS
                    Offset(center.x + cos(angle) * studOrbit, center.y + sin(angle) * studOrbit)
                }
                val shineTopLeft = Offset(center.x - discRadius * SHINE_HALF_WIDTH, center.y - discRadius * SHINE_TOP)
                val shineSize = Size(discRadius * 2 * SHINE_HALF_WIDTH, discRadius * SHINE_HEIGHT)
                onDrawBehind {
                    drawCircle(gold, radius, center)
                    for (index in studs.indices) drawCircle(DialogPalette.Stud, studRadius, studs[index])
                    drawCircle(glaze, discRadius, center)
                    drawOval(DialogPalette.Shine, shineTopLeft, shineSize)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(UiConfig.DialogEmblemSize), contentAlignment = Alignment.Center) { emblem() }
    }
}

/** Gold rays fading outwards, turning slowly; the rotation is read in the layer, not in composition. */
@Composable
private fun SunRays(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "dialogRays")
    val turn = transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN_DEGREES,
        animationSpec = infiniteRepeatable(tween(UiConfig.DialogRaysTurnMillis, easing = LinearEasing)),
        label = "dialogRaysTurn",
    )
    Spacer(
        modifier
            .graphicsLayer { rotationZ = turn.value }
            .drawWithCache {
                val radius = size.minDimension / 2
                val center = size.center
                val step = FULL_TURN_RADIANS / UiConfig.DialogRaysCount
                val halfWidth = step * RAY_WIDTH_SHARE / 2
                val rays = Path().apply {
                    repeat(UiConfig.DialogRaysCount) { index ->
                        val angle = index * step
                        moveTo(center.x, center.y)
                        lineTo(center.x + cos(angle - halfWidth) * radius, center.y + sin(angle - halfWidth) * radius)
                        lineTo(center.x + cos(angle + halfWidth) * radius, center.y + sin(angle + halfWidth) * radius)
                        close()
                    }
                }
                val glow = Brush.radialGradient(listOf(DialogPalette.RaysCenter, Color.Transparent), center, radius)
                onDrawBehind { drawPath(rays, glow) }
            },
    )
}

/** A girih star between two gold lines that fade out towards the sides. */
@Composable
private fun OrnamentDivider() {
    Spacer(
        Modifier
            .fillMaxWidth(UiConfig.OrnamentDividerWidthShare)
            .height(UiConfig.OrnamentDividerHeight)
            .drawWithCache {
                val middle = size.center
                val outer = size.height / 2
                val star = starPath(middle, outer, outer * GIRIH_INNER_SHARE, GIRIH_POINTS)
                val gap = outer * DIVIDER_GAP_SHARE
                val lineWidth = UiConfig.OrnamentLineWidth.toPx()
                val left = Brush.horizontalGradient(listOf(Color.Transparent, DialogPalette.Ornament), startX = 0f, endX = middle.x - gap)
                val right = Brush.horizontalGradient(listOf(DialogPalette.Ornament, Color.Transparent), startX = middle.x + gap, endX = size.width)
                onDrawBehind {
                    drawLine(left, Offset(0f, middle.y), Offset(middle.x - gap, middle.y), lineWidth, StrokeCap.Round)
                    drawLine(right, Offset(middle.x + gap, middle.y), Offset(size.width, middle.y), lineWidth, StrokeCap.Round)
                    drawPath(star, DialogPalette.Ornament)
                }
            },
    )
}

private const val FULL_TURN_DEGREES = 360f
private const val FULL_TURN_RADIANS = (2 * PI).toFloat()

private const val CORNER_ORNAMENT_REACH = 0.3f
private const val CORNER_ORNAMENT_INNER = 0.42f
private const val CORNER_ORNAMENT_POINTS = 4

private const val GLAZE_LIGHT_SHIFT = 0.35f
private const val MEDALLION_STUDS = 8
private const val STUD_SHARE = 0.22f
private const val SHINE_HALF_WIDTH = 0.62f
private const val SHINE_TOP = 0.86f
private const val SHINE_HEIGHT = 0.7f

private const val RAY_WIDTH_SHARE = 0.5f

private const val GIRIH_POINTS = 8
private const val GIRIH_INNER_SHARE = 0.55f
private const val DIVIDER_GAP_SHARE = 1.8f
