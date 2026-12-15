package com.yuno

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.RectF
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Real 43-frame hand-painted Sakuga toggle sprite rendered by native Android Canvas.
 *
 * Asset copied unchanged from upstream toggle/toggle.js (MIT).
 * Upstream frames: 300×325, 8 columns, 43 total, 30 frames/second on,
 * frames 11..0 on the reverse/off transition. Unlike the earlier generic
 * spring switch, this draws the actual original frames.
 *
 * The sprite is decoded once per process and off the UI thread. The 30fps
 * sequence is only advanced on checked-state changes. Both Yuno skins use the
 * same original artwork; tint/refraction may eventually differ by skin.
 */
private object SakugaToggleArt {
    @Volatile private var cached: Bitmap? = null

    fun get(context: Context): Bitmap? {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: runCatching {
                val encoded = context.resources.openRawResource(R.raw.sakuga_toggle_original_43)
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val bytes = Base64.decode(encoded.trim(), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()?.also { cached = it }
        }
    }
}

@Composable
internal fun SakugaPaintedToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(initialValue = null, context) {
        value = withContext(Dispatchers.Default) { SakugaToggleArt.get(context) }
    }
    val reduced = rememberReducedMotion() || !SakugaAppearance.effectsEnabled
    var currentFrame by remember { mutableIntStateOf(if (checked) 42 else 0) }
    var lastChecked by remember { mutableStateOf(checked) }

    LaunchedEffect(checked, bitmap, reduced) {
        if (bitmap == null) return@LaunchedEffect
        if (lastChecked == checked || reduced) {
            currentFrame = if (checked) 42 else 0
            lastChecked = checked
            return@LaunchedEffect
        }
        lastChecked = checked
        val frames = if (checked) 0..42 else 11 downTo 0
        for (index in frames) {
            currentFrame = index
            delay(1000L / 30L)
        }
    }

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .then(
                if (onCheckedChange == null) Modifier
                else Modifier.minimumInteractiveComponentSize().toggleable(
                    value = checked,
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
            )
            .size(64.dp, 38.dp),
    ) {
        Canvas(Modifier.matchParentSize().drawWithContent {
            drawContent()
        }) {
            val art = bitmap
            if (art != null && !art.isRecycled) {
                val frame = currentFrame.coerceIn(0, 42)
                val srcX = (frame % 8) * 300
                val srcY = (frame / 8) * 325
                val dstW = size.width * 1.45f
                val dstH = dstW * (325f / 300f)
                val left = (size.width - dstW) * 0.5f
                val top = (size.height - dstH) * 0.5f
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawBitmap(
                        art,
                        Rect(srcX, srcY, srcX + 300, srcY + 325),
                        RectF(left, top, left + dstW, top + dstH),
                        null,
                    )
                }
            }
        }
    }
}
