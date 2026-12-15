package com.yuno

import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Single pointer-transparent native Canvas overlay for all control impacts.
 * Follows the Sakuga VFX source architecture: one canvas, no WebView, no
 * per-control particle view hierarchy. Nothing renders when idle.
 *
 * The source button's effect vocabulary is preserved: 17-spike impact burst,
 * 11 directional shards, four corner smoke clusters, three dissipating rings.
 * English "BAM!" replaces the traced katakana. The original brush-path parity
 * remains tracked separately; these native geometries are not exact traced art.
 */
internal enum class SakugaFxKind { Impact, SeekForward, SeekBack, SwitchTab, PullRefresh, Toggle }

internal data class SakugaBurst(
    val center: Offset,
    val width: Float,
    val height: Float,
    val strength: Float,
    val kind: SakugaFxKind = SakugaFxKind.Impact,
)

internal object SakugaFxBus {
    val events = MutableSharedFlow<SakugaBurst>(
        extraBufferCapacity = 48,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    fun impact(burst: SakugaBurst) { events.tryEmit(burst) }
}

private data class LiveSakugaBurst(val burst: SakugaBurst, val startNanos: Long)

@Composable
internal fun SakugaGlobalFxOverlay(modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    var active by remember { mutableStateOf(emptyList<LiveSakugaBurst>()) }
    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }
    // Text never inherits a dark-violet fill on a dark player: readable in
    // both light/dark modes and both Sakura visual systems.
    val dark = isDarkTheme()
    val ink = if (dark) Color(0xFFFAF6FF) else Color(0xFF292044)
    val lavender = Color(0xFFB5A3F3)
    val pink = Color(0xFFFF6AAB)
    val lettering = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD_ITALIC)
            textAlign = AndroidPaint.Align.CENTER
            textSize = 35f
            strokeJoin = AndroidPaint.Join.ROUND
        }
    }

    LaunchedEffect(Unit) {
        SakugaFxBus.events.collect { event ->
            if (!reduced && event.strength > 0f) {
                active = (active + LiveSakugaBurst(event, System.nanoTime())).takeLast(10)
            }
        }
    }
    LaunchedEffect(active.isNotEmpty()) {
        while (active.isNotEmpty() && isActive) {
            withFrameNanos { now ->
                frameNanos = now
                active = active.filter { now - it.startNanos < 1_240_000_000L }
            }
        }
    }
    if (reduced || active.isEmpty()) return

    Canvas(modifier.fillMaxSize()) {
        for (live in active) {
            val t = ((frameNanos - live.startNanos).toFloat() / 1_000_000_000f).coerceAtLeast(0f)
            val center = live.burst.center
            val impact = live.burst.strength.coerceIn(0.65f, 1.5f)
            // Source: radial 17-spike burst behind the primary control,
            // reaching ~98 px before decaying over 0.48 seconds.
            if (t < 0.48f) {
                val progress = (t / 0.48f).coerceIn(0f, 1f)
                val alpha = (1f - progress) * (1f - progress) * 0.80f
                for (i in 0 until 17) {
                    val a = (i * 2.0 * PI / 17.0).toFloat()
                    val base = 18f + progress * 12f
                    val tip = (64f + progress * 50f) * impact
                    val spread = 0.033f
                    val p = Path().apply {
                        moveTo(center.x + cos(a - spread) * base, center.y + sin(a - spread) * base)
                        lineTo(center.x + cos(a) * tip, center.y + sin(a) * tip)
                        lineTo(center.x + cos(a + spread) * base, center.y + sin(a + spread) * base)
                        close()
                    }
                    drawPath(p, if (i % 5 == 0) pink.copy(alpha = alpha) else lavender.copy(alpha = alpha))
                }
            }
            // Eleven flat-shaded debris shards with a shallow gravity arc.
            if (t < 0.94f) {
                val fade = (1f - t / 0.94f).coerceIn(0f, 1f)
                for (i in 0 until 11) {
                    val a = (i * 2.0 * PI / 11.0 - PI * 0.38).toFloat()
                    val dist = (20f + 160f * t) * impact
                    val x = center.x + cos(a) * dist
                    val y = center.y + sin(a) * dist + 210f * t * t
                    val r = 8f * fade * impact
                    if (r <= 0.5f) continue
                    val p = Path().apply {
                        moveTo(x, y - r)
                        lineTo(x + r * 0.8f, y + r)
                        lineTo(x - r * 0.85f, y + r * 0.5f)
                        close()
                    }
                    drawPath(p, if (i % 4 == 0) pink.copy(alpha = fade) else lavender.copy(alpha = fade))
                }
            }
            // Four corner smoke clusters; no bitmap allocation in the render loop.
            if (t < 1.05f) {
                val fade = (1f - t / 1.05f).coerceIn(0f, 1f)
                val w = max(live.burst.width * 0.5f, 28f)
                val h = max(live.burst.height * 0.45f, 18f)
                for (corner in 0..3) {
                    val sx = if (corner % 2 == 0) -1f else 1f
                    val sy = if (corner < 2) -1f else 1f
                    val tx = center.x + sx * (w + 7f + t * 43f)
                    val ty = center.y + sy * h + sy * 22f * t - t * t * 28f
                    for (p in 0 until 4) {
                        val r = (8f + p * 2.3f + 13f * t) * fade * impact
                        drawCircle(
                            color = if (p % 2 == 0) lavender.copy(alpha = fade * 0.5f) else ink.copy(alpha = fade * 0.4f),
                            radius = r,
                            center = Offset(tx + (p - 1.5f) * 7f, ty + (p % 2) * 8f),
                        )
                    }
                }
            }
            // Three successive smoke rings rise and disperse after impact.
            for (i in 0 until 3) {
                val elapsed = t - 0.2f - i * 0.09f
                if (elapsed < 0f || elapsed >= 0.94f) continue
                val fade = 1f - elapsed / 0.94f
                val rad = (16f + i * 11f + elapsed * 16f) * impact
                drawCircle(
                    color = lavender.copy(alpha = fade * 0.58f),
                    radius = rad,
                    center = Offset(center.x + 6f + i * 24f, center.y - 44f - elapsed * 38f),
                    style = Stroke(width = 4f * fade + 0.4f),
                )
            }
            // Preserve Sakuga impact semantics in English, with an action-specific
            // word instead of showing a generic BAM on every interaction.
            if (t > 0.06f && t < 0.98f) {
                val opacity = when {
                    t < 0.18f -> (t - 0.06f) / 0.12f
                    t > 0.68f -> (0.98f - t) / 0.3f
                    else -> 1f
                }.coerceIn(0f, 1f)
                drawIntoCanvas { native ->
                    val word = when (live.burst.kind) {
                        SakugaFxKind.Impact -> "BAM!"
                        SakugaFxKind.SeekForward, SakugaFxKind.SeekBack -> "WHOOSH!"
                        SakugaFxKind.SwitchTab -> "SWISH!"
                        SakugaFxKind.PullRefresh -> "SPLASH!"
                        SakugaFxKind.Toggle -> "SNAP!"
                    }
                    lettering.color = if (dark) Color(0xFF0D0A21).toArgb() else ink.toArgb()
                    lettering.alpha = (255f * opacity).toInt()
                    lettering.style = AndroidPaint.Style.STROKE
                    lettering.strokeWidth = 5.5f
                    native.nativeCanvas.drawText(word, center.x + 8f, center.y - 78f * impact, lettering)
                    lettering.color = if (dark) Color(0xFFE7D7FF).toArgb() else pink.toArgb()
                    lettering.style = AndroidPaint.Style.FILL
                    native.nativeCanvas.drawText(word, center.x + 8f, center.y - 78f * impact, lettering)
                }
            }
        }
    }
}
