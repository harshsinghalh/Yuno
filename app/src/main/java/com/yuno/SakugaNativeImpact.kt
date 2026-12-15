package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * First true native Compose port prototype of the upstream Sakuga Button.
 * Source: finktheartist/sakuga-vfx/button/button.js.
 * Sequence: pressed squash -> one-frame inverse -> radial wedges/chips ->
 * English impact text -> elastic recovery. This is a native approximation;
 * traced SVG assets and exact reference-frame QA remain to be implemented.
 */
@Composable
internal fun SakugaImpactButton(
    text: String,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val intensity = SakugaAppearance.intensity
    val glass = SakugaAppearance.style == SakugaAppearance.Style.Glass && isGlassSupported()
    val effect = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.72f else 1f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.48f, stiffness = 610f),
        label = "sakugaNativeImpactScale",
    )
    val ink = if (glass) Color.White else Color(0xFF252043)
    val surface = if (glass) Color(0xBA293852) else Color(0xFFFAF9FF)
    val accent = Color(0xFFBAA7FF)
    val effectProgress = effect.value
    val showFx = !reduced && intensity > 0f && effectProgress > 0.01f
    val ringProgress = (1f - effectProgress).coerceIn(0f, 1f)

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(285.dp).height(130.dp), contentAlignment = Alignment.Center) {
            if (showFx) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.53f
                    val spread = 30f + ringProgress * 78f * intensity
                    val opacity = effectProgress.coerceIn(0f, 1f)
                    // Fixed 16 directions, no randomness, deterministic for frame comparisons.
                    for (i in 0 until 16) {
                        val a = (i * 2.0 * PI / 16.0).toFloat()
                        val sx = cx + cos(a) * spread
                        val sy = cy + sin(a) * spread
                        val ex = cx + cos(a) * (spread + 12f * effectProgress)
                        val ey = cy + sin(a) * (spread + 12f * effectProgress)
                        drawLine(
                            color = if (i % 3 == 0) Color(0xFFEF72B8).copy(alpha = opacity) else accent.copy(alpha = opacity),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = if (i % 2 == 0) 4f else 2f,
                        )
                    }
                    for (i in 0 until 7) {
                        val a = (i * 2.0 * PI / 7.0).toFloat() + 0.3f
                        val dist = (24f + ringProgress * 72f) * intensity
                        drawCircle(
                            color = accent.copy(alpha = opacity * 0.85f),
                            radius = 3f + (i % 3) * 1.2f,
                            center = Offset(cx + cos(a) * dist, cy + sin(a) * dist),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(185.dp).height(53.dp)
                    .graphicsLayer { scaleX = if (showFx && ringProgress < 0.25f) 1.12f else scale; scaleY = scale }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (showFx && ringProgress < 0.2f) ink else surface)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        onClick()
                        if (!reduced && intensity > 0f) {
                            scope.launch {
                                effect.snapTo(1f)
                                effect.animateTo(0f, animationSpec = tween((690 * intensity).toInt().coerceAtLeast(250)))
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(text, color = if (showFx && ringProgress < 0.2f) surface else ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            if (showFx && ringProgress > 0.07f && ringProgress < 0.85f) {
                Text(
                    "BAM!",
                    color = if (glass) Color.White else Color(0xFF7F68D9),
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 4.dp)
                        .graphicsLayer { alpha = (effectProgress * 2f).coerceIn(0f, 1f) },
                )
            }
        }
    }
}
