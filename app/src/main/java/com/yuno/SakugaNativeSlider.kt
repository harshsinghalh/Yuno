package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Native spring-follow seek/volume slider prototype from sakuga-vfx/slider.
 * Gesture values update without delay, while only the visible teardrop
 * thumb follows a spring. Supports tap and drag. Original cloud path/frame
 * parity is NOT complete: see docs/sakuga-port-matrix.md.
 */
@Composable
internal fun SakugaNativeSlider(
    modifier: Modifier = Modifier,
    label: String = "Playback timeline",
    onValueChange: (Float) -> Unit = {},
) {
    var value by remember { mutableFloatStateOf(0.35f) }
    var dragging by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(0f) }
    val thumb = remember { Animatable(0.35f) }
    val reduced = rememberReducedMotion()
    val intensity = SakugaAppearance.intensity
    val glass = SakugaAppearance.style == SakugaAppearance.Style.Glass
    val fg = if (glass) Color(0xFFC6BAFF) else Color(0xFF8172DD)
    val track = if (glass) Color(0xFF5B6784) else Color(0xFFD2D0E7)

    LaunchedEffect(value, reduced) {
        if (reduced || intensity == 0f) thumb.snapTo(value)
        else thumb.animateTo(value, spring(dampingRatio = 0.68f, stiffness = 320f))
    }

    Column(modifier) {
        Text(
            "$label · ${(value * 100).toInt()}%",
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 18.dp, bottom = 5.dp),
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(70.dp)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        value = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(value)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true; speed = 0f },
                        onDragEnd = { dragging = false; speed = 0f },
                        onDragCancel = { dragging = false; speed = 0f },
                    ) { change, delta ->
                        change.consume()
                        val next = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        speed = speed * 0.7f + abs(delta.x) * 0.3f
                        value = next
                        onValueChange(next)
                    }
                },
        ) {
            val py = size.height * 0.52f
            val left = 24f
            val right = size.width - 24f
            val width = right - left
            val actualX = left + value * width
            val visualX = left + thumb.value * width
            drawLine(track, Offset(left, py), Offset(right, py), strokeWidth = 7f, cap = StrokeCap.Round)
            drawLine(fg, Offset(left, py), Offset(actualX, py), strokeWidth = 7f, cap = StrokeCap.Round)
            if (dragging && !reduced && intensity > 0f && speed > 1f) {
                // Compact native puff bank behind high-speed thumb movement.
                for (i in 0 until 5) {
                    drawCircle(
                        color = Color.White.copy(alpha = (0.48f - i * 0.07f) * intensity.coerceAtMost(1f)),
                        radius = (5f + i * 1.7f) * intensity,
                        center = Offset(visualX - 14f - i * 7f, py - 8f - (i % 2) * 5f),
                    )
                }
            }
            val lag = actualX - visualX
            val r = if (dragging) 12f else 9f
            // Teardrop silhouette, prolonged into the gesture direction.
            drawCircle(fg, r, Offset(visualX, py))
            if (dragging && !reduced && abs(lag) > 2f) {
                drawLine(
                    color = fg.copy(alpha = 0.8f),
                    start = Offset(visualX, py),
                    end = Offset(visualX + lag.coerceIn(-16f, 16f), py - 4f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
