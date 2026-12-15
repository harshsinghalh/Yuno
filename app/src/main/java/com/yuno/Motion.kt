package com.yuno

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection

/**
 * The single motion vocabulary (shared with Castii). Tuning dials:
 *  - [Emphasized] ease-out for page changes and small reveals.
 *  - [Morph] the slow-start, single-soft-overshoot curve for the player morph.
 */
object Motion {
    val Emphasized = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)
    val Morph = CubicBezierEasing(0.35f, 0f, 0.15f, 1.12f)
    /** Emphasized accelerate: things leaving (cleared queue cards sliding away). */
    val Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    /** A spring-like pop with one overshoot, for things driven by a progress (no time of their own). */
    val Pop = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    const val PageEnterMs = 220
    const val PageRiseMs = 280
    const val PageExitMs = 90
    /** Tap-initiated open: slow start so the eye sees where the video grows from. */
    const val MorphMs = 480
    /** Tap/back-initiated collapse. Gesture releases use PlayerMorph's spring instead. */
    const val CollapseMs = 380
    /** Overlay controls hide after this long without a touch while playing. */
    const val ControlsHideMs = 2_000L
    /** Scrub thumb, track tint, and controls hide/show together. */
    const val ScrubChromeMs = 220
    /** Press-and-hold on the video before temporary 2× playback starts. */
    const val HoldSpeedMs = 580L

    /** Settings page enter/exit (Ledgii / Moodii spatial). */
    fun <T> MoodiiSpatial(): AnimationSpec<T> = spring(dampingRatio = 0.82f, stiffness = 380f)
}

/** True when animations are off system-wide; all motion collapses to instant switches. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) == 0f
    }
}

/**
 * Tap target with the app's press feedback: a small scale-down while held and a quick
 * spring back, done as a layer transform (no relayout). No ripple.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    /** A hold lifts this row into the blurred menu. */
    lift: Boolean = false,
    /**
     * Side padding drawn inside a lifted row, between its edge and its content.
     * Left out of the picture, as BitChord's [liftPadding]: the thumbnail sits
     * on the plate, not a gutter in from the left.
     */
    liftPadding: PaddingValues = PaddingValues(),
    onLongClick: (() -> Unit)? = null,
    fxKind: SakugaDesign.Effect = SakugaDesign.Effect.Impact,
    fxDirection: Int = 0,
    onClick: () -> Unit,
): Modifier = composed {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val capture = rememberHoldCapture()
    val strength = SakugaDesign.strength(fxKind)
    val bus = LocalSakugaImpact.current?.takeIf { it.view === view }
    val word = SakugaDesign.enabled(SakugaDesign.Effect.Lettering)
    // Plain holder: geometry changes do not recompose every button while scrolling.
    val bounds = remember { arrayOfNulls<Rect>(1) }
    val motionOn = !reduced && strength > 0f
    val scope = rememberCoroutineScope()
    val burst = remember { Animatable(0f) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    // A lifted row is not press-scaled. The scale springs back through the
    // centre and the thumbnail on a wide row slides sideways and returns;
    // BitChord's hold leaves the row where it is and lifts a copy of that.
    val scale by animateFloatAsState(
        targetValue = if (!lift && pressed && motionOn) pressedScale else 1f,
        animationSpec = if (motionOn) spring(dampingRatio = 0.6f, stiffness = 1400f) else androidx.compose.animation.core.snap(),
        label = "pressScale",
    )
    val drawn = this.onGloballyPositioned { bounds[0] = if(it.isAttached) it.boundsInRoot() else null }.drawWithContent {
        drawContent()
        val p = burst.value.coerceIn(0f, 1f)
        if (p > 0f && strength > 0f && !reduced && !lift && size.minDimension < 110.dp.toPx()) {
            val travel = (1f - p) * 16.dp.toPx() * strength
            val radius = size.minDimension * 0.40f
            if (fxKind == SakugaDesign.Effect.Seek) {
                val direction = if (fxDirection < 0) -1f else 1f
                for (i in 0..4) {
                    val y = center.y + (i - 2) * 5.dp.toPx()
                    val tail = center.x + direction * (radius * 0.45f + travel)
                    drawLine(SakugaLilac.copy(alpha = p * 0.9f),
                        Offset(tail, y), Offset(tail - direction * (12f - 1.6f * kotlin.math.abs(i-2)).dp.toPx(), y),
                        strokeWidth = (if (i == 2) 2.4f else 1.2f).dp.toPx(), cap = StrokeCap.Round)
                }
            } else {
                for (i in 0..7) {
                    val a = (i * PI / 4).toFloat()
                    val u = Offset(cos(a), sin(a))
                    val v = Offset(-u.y, u.x)
                    val root = center + u * (radius + travel)
                    val tip = root + u * (if (i % 2 == 0) 11.dp.toPx() else 6.dp.toPx())
                    val spread = v * 2.dp.toPx()
                    drawPath(Path().apply {
                        moveTo((root-spread).x, (root-spread).y)
                        lineTo(tip.x, tip.y)
                        lineTo((root+spread).x, (root+spread).y)
                        close()
                    }, if(i % 3 == 0) SakugaPink.copy(alpha=p) else SakugaLilac.copy(alpha=p))
                }
                val puff = 3.dp.toPx() + travel * 0.20f
                drawCircle(SakugaLilac.copy(alpha = p * 0.64f), puff, center + Offset(radius + travel, radius * .42f))
                drawCircle(SakugaLilac.copy(alpha = p * 0.54f), puff*.78f, center + Offset(-radius - travel, -radius * .42f))
            }
        }
    }
    val layer = if (lift) drawn else drawn.graphicsLayer { scaleX = scale; scaleY = scale }
    // Disabled: no click handling at all, so taps fall through to what's underneath
    // (a disabled combinedClickable still swallows them — e.g. hidden video controls
    // blocking the tap that should bring them back).
    if (!enabled) return@composed layer
    layer
        .then(if (lift) Modifier.captureHold(capture) else Modifier)
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { long ->
                {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    if (lift) {
                        with(density) {
                            capture.trimLeft = liftPadding.calculateLeftPadding(layoutDirection).toPx()
                            capture.trimRight = liftPadding.calculateRightPadding(layoutDirection).toPx()
                        }
                        capture.onHold()
                    }
                    long()
                }
            },
            onClick = {
                if (motionOn && !lift) {
                    val rect = bounds[0]
                    val small = rect != null && minOf(rect.width,rect.height) < with(density) { 110.dp.toPx() } &&
                        rect.width < with(density) { 220.dp.toPx() }
                    if (bus != null && rect != null && small) {
                        bus.emit(rect,fxKind,fxDirection,strength,word)
                    } else if (bus == null || !small) scope.launch {
                        burst.snapTo(1f)
                        burst.animateTo(0f, tween((290f * strength).toInt().coerceAtLeast(140)))
                    }
                }
                onClick()
            },
        )
}

class BarHaptics(private val view: android.view.View) {
    fun tick() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun select() { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
}

@Composable
fun rememberBarHaptics(): BarHaptics {
    val view = LocalView.current
    return remember(view) { BarHaptics(view) }
}
