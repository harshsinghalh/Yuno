package com.yuno

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The exact original 43-frame painted Sakuga toggle sheet, licensed MIT.
 * Source: finktheartist/sakuga-vfx, toggle/frames.webp and toggle/toggle.js.
 * Forward sequence 0..42, reverse sequence 11..0, 30 frames per second.
 * One asynchronously decoded bitmap per process. No per-frame decoding.
 * Both skins share the painted art; fallback controls remain functional.
 */
private object ToggleSheet {
    @Volatile private var cached: Bitmap? = null
    @Volatile private var attempted = false
    fun get(context: Context): Bitmap? {
        cached?.let { return it }
        return synchronized(this) {
            if (!attempted) {
                attempted = true
                cached = runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.sakuga_toggle_sheet)
                }.getOrNull()
            }
            cached
        }
    }
}

internal class SwitchArt(val bitmap: Bitmap, val frame: State<Int>)

@Composable
internal fun rememberSakugaSwitchArt(checked: Boolean): SwitchArt? {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(null, context) {
        value = withContext(Dispatchers.IO) { ToggleSheet.get(context) }
    }
    val reduced = rememberReducedMotion() || SakugaDesign.strength(SakugaDesign.Effect.Toggle) <= 0f
    val frame = remember { mutableIntStateOf(if (checked) 42 else 0) }
    var previous by remember { mutableStateOf(checked) }
    LaunchedEffect(checked, bitmap, reduced) {
        val changed = previous != checked
        previous = checked
        if (bitmap == null || reduced || !changed) {
            frame.intValue = if (checked) 42 else 0
            return@LaunchedEffect
        }
        val first = withFrameNanos { it }
        val last = if (checked) 42 else 11
        while (true) {
            val now = withFrameNanos { it }
            val i = (((now - first) / 1_000_000_000.0) * 30).toInt().coerceIn(0, last)
            frame.intValue = if (checked) i else 11-i
            if (i == last) break
        }
    }
    return bitmap?.let { SwitchArt(it, frame) }
}

/** Uses the source canvas registration, drawing transparent FX beyond the switch body. */
internal fun Modifier.paintSakugaSwitch(art: SwitchArt): Modifier = drawBehind {
    val i = art.frame.value.coerceIn(0, 42)
    val x = (i % 8) * 300
    val y = (i / 8) * 325
    val width = size.width * 150f / 108f
    val height = size.height * 162.5f / 54f
    val left = (size.width - width) / 2f
    val top = size.height / 2f - size.height * 115.6f / 54f
    drawIntoCanvas { c ->
        c.nativeCanvas.drawBitmap(art.bitmap, Rect(x,y,x+300,y+325),
            RectF(left,top,left+width,top+height), Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
