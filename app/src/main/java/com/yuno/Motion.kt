package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.provider.Settings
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
    pressedScale: Float = SakugaMotion.PressCompression,
    /** A hold lifts this row into the blurred menu. */
    lift: Boolean = false,
    /**
     * Side padding drawn inside a lifted row, between its edge and its content.
     * Left out of the picture, as BitChord's [liftPadding]: the thumbnail sits
     * on the plate, not a gutter in from the left.
     */
    liftPadding: PaddingValues = PaddingValues(),
    onLongClick: (() -> Unit)? = null,
    fxKind: SakugaFxKind = SakugaFxKind.Impact,
    onClick: () -> Unit,
): Modifier = composed {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val impact = remember { Animatable(0f) }
    val fxLevel = SakugaAppearance.intensity
    val capture = rememberHoldCapture()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    // A lifted row is not press-scaled. The scale springs back through the
    // centre and the thumbnail on a wide row slides sideways and returns;
    // BitChord's hold leaves the row where it is and lifts a copy of that.
    val scale by animateFloatAsState(
        targetValue = if (!lift && pressed && !reduced) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 1400f),
        label = "pressScale",
    )
    val withImpact = this.drawWithContent {
        drawContent()
        val p = impact.value
        if (p > 0.01f && !reduced && fxLevel > 0f) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val amount = (1f - p) * 14f * fxLevel
            val accent = Color(0xFFC3AEFF)
            // Low-cost, consistent eight-wedge impact layer over the clicked control.
            // Not a substitute for each source-specific Sakuga VFX renderer.
            for (i in 0 until 8) {
                val a = (i * PI / 4).toFloat()
                val x1 = cx + cos(a) * (size.minDimension * 0.38f + amount)
                val y1 = cy + sin(a) * (size.minDimension * 0.38f + amount)
                val x2 = cx + cos(a) * (size.minDimension * 0.48f + amount)
                val y2 = cy + sin(a) * (size.minDimension * 0.48f + amount)
                drawLine(
                    color = accent.copy(alpha = p.coerceIn(0f, 1f)),
                    start = Offset(x1, y1), end = Offset(x2, y2),
                    strokeWidth = if (i % 2 == 0) 3f else 1.7f,
                )
            }
        }
    }
    val layer = if (lift) withImpact else withImpact.graphicsLayer { scaleX = scale; scaleY = scale }
    var screenCenter by remember { mutableStateOf(Offset.Zero) }
    var controlSize by remember { mutableStateOf(Offset.Zero) }
    val tracked = layer.onGloballyPositioned { coordinates ->
        val pos = coordinates.positionInRoot()
        screenCenter = Offset(pos.x + coordinates.size.width * 0.5f, pos.y + coordinates.size.height * 0.5f)
        controlSize = Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())
    }
    // Disabled: no click handling at all, so taps fall through to what's underneath
    // (a disabled combinedClickable still swallows them — e.g. hidden video controls
    // blocking the tap that should bring them back).
    if (!enabled) return@composed tracked
    tracked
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
                if (!reduced && fxLevel > 0f) {
                    scope.launch {
                        impact.snapTo(1f)
                        impact.animateTo(0f, tween((340f * fxLevel).toInt().coerceAtLeast(140)))
                    }
                }
                if (!reduced && fxLevel > 0f && controlSize.x > 0f && controlSize.y > 0f) {
                    SakugaFxBus.impact(
                        SakugaBurst(screenCenter, controlSize.x, controlSize.y, fxLevel, fxKind)
                    )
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
