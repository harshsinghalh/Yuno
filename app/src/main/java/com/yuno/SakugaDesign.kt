package com.yuno

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Native appearance settings. No WebView, account access or additional permissions. */
object SakugaDesign {
    enum class Effect(val title: String, val detail: String) {
        Impact("Button impacts", "Cel wedges and cloud puffs on activation"),
        Seek("Seek effects", "Directional speed lines on video seek"),
        Refresh("Pull-to-refresh effects", "Elastic liquid silhouette and rotating arc"),
        Navigation("Navigation effects", "Spring travel and landing wedges"),
        Menu("Menu effects", "Fast seam reveal and settling animation"),
        Toggle("Painted switch effects", "Original 43-frame Sakuga switch art"),
        Segmented("Segmented selection effects", "Flash-step afterimages, skid and landing sparkle"),
        Input("Search input effects", "Caret dust, focus border and entry motion"),
        Slider("Timeline slider effects", "Spring-follow thumb, teardrop smear and directional clouds"),
        Checkbox("Checkbox effects", "Crescent cuts, crystal chips and drawn check"),
        Radio("Radio effects", "Spring dot, fan wedges and cloud puffs"),
        Toast("Toast effects", "Smear arrival, dust landing and shrink exit"),
        Dialog("Dialog effects", "Vertical smear and crater landing"),
        Progress("Progress effects", "Storm-cloud leading edge and completion burst"),
        Copy("Copy effects", "Shutter impact, starburst and English confirmation"),
        Stepper("Numeric step effects", "Stacked afterimages and vertical motion lines"),
        Dial("Speed ruler effects", "Redline arc and rising energy sparks"),
        Composer("Comment composer effects", "Caret crystals and launch plume"),
        Accordion("Accordion effects", "Wind-ribbon unfold and closing snap"),
        Swipe("Swipe deck effects", "Direction-linked edge smears"),
        Hold("Hold-speed effects", "Suction lines and release shards"),
        Popover("Popover effects", "Cylindrical unfold and smoke ring"),
        Notify("Stack clearing effects", "Staggered row flight and exhaust"),
        Sortable("Queue sorting effects", "Drag target brackets and lift"),
        Command("Search focus effects", "Manga focus lines"),
        Lettering("English impact lettering", "English manga words on interaction"),
        Tooltip("Tooltip effects", "Spring reveal, ink streaks and dust")
    }
    enum class Level(val title: String, val amount: Float) {
        Minimal("Minimal", 0f), Original("Original", 1f), Cinematic("Cinematic", 1.35f)
    }
    private var prefs: SharedPreferences? = null
    var level by mutableStateOf(Level.Original)
        private set
    var blur by mutableStateOf(1)
        private set
    var outline by mutableStateOf(1)
        private set
    private var disabled by mutableStateOf(setOf<String>())
    fun init(context: Context) {
        prefs = context.getSharedPreferences("sakuga_clean_design", Context.MODE_PRIVATE)
        val p = prefs ?: return
        level = Level.entries.firstOrNull { it.name == p.getString("level", null) } ?: Level.Original
        blur = p.getInt("blur", 1).coerceIn(0, 2)
        outline = p.getInt("outline", 1).coerceIn(0, 2)
        disabled = p.getStringSet("disabled", emptySet())?.toSet() ?: emptySet()
    }
    fun selectLevel(i: Int) {
        level = Level.entries[i.coerceIn(0, Level.entries.lastIndex)]
        prefs?.edit()?.putString("level", level.name)?.apply()
    }
    fun selectBlur(i: Int) {
        blur = i.coerceIn(0, 2)
        prefs?.edit()?.putInt("blur", blur)?.apply()
    }
    fun selectOutline(i: Int) {
        outline = i.coerceIn(0, 2)
        prefs?.edit()?.putInt("outline", outline)?.apply()
    }
    fun setEnabled(effect: Effect, value: Boolean) {
        disabled = if (value) disabled - effect.name else disabled + effect.name
        prefs?.edit()?.putStringSet("disabled", disabled)?.apply()
    }
    fun enabled(effect: Effect) = effect.name !in disabled
    fun strength(effect: Effect): Float = if (enabled(effect)) level.amount else 0f
    val blurMultiplier get() = listOf(0.55f, 1f, 1.55f)[blur]
    val outlineWidth get() = listOf(1f, 1.8f, 2.6f)[outline].dp
}

internal val SakugaInk = Color(0xFF242043)
internal val SakugaPaper = Color(0xFFFFFCFF)
internal val SakugaLilac = Color(0xFFB6A2F6)
internal val SakugaPink = Color(0xFFFF61AB)

@Composable
internal fun sakugaPlayerInk(): Color = if (LocalLiquidGlassEnabled.current) Color.White else SakugaInk

/** Same hit box and layout in both skins. The solid treatment has a hard lilac offset. */
@Composable
internal fun Modifier.sakugaPlayerChrome(radius: Dp = 12.dp, selected: Boolean = false): Modifier {
    val shape = RoundedCornerShape(radius)
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val line = SakugaDesign.outlineWidth
    if (glass) {
        return this.lightweightLiquidGlass(shape, Color(0x99403963))
            .border((line.value * 0.42f).dp, Color.White.copy(alpha = if (selected) 0.72f else 0.42f), shape)
    }
    return this.drawBehind {
        val r = radius.toPx()
        val offset = 2.5.dp.toPx()
        drawRoundRect(SakugaLilac, topLeft = Offset(offset, offset), size = size, cornerRadius = CornerRadius(r))
    }.background(if (selected) Color(0xFFE6DBFF) else SakugaPaper, shape)
        .border(line, SakugaInk, shape)
        .clip(shape)
}

/** Circular refresh ornament driven by the existing real nested-scroll state. */
@Composable
internal fun SakugaRefreshLens(
    state: BarPullRefreshState,
    refreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val fx = SakugaDesign.strength(SakugaDesign.Effect.Refresh)
    val reduced = rememberReducedMotion()
    val pull = state.fill()
    val splash = state.jump.coerceIn(0f, 1f)
    if (fx <= 0f || reduced || (!refreshing && pull <= 0.025f && splash <= 0.001f)) return
    val rotation = if (refreshing) {
        val clock = rememberInfiniteTransition(label = "refreshArc")
        val angle by clock.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
            label = "refreshRotation"
        )
        angle
    } else pull * 280f
    val glass = LocalLiquidGlassEnabled.current
    val ink = if (glass) MaterialTheme.colorScheme.onSurface else SakugaInk
    Box(modifier.size(62.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension * (0.27f + 0.11f * pull)
            val p = center
            val stretch = if (refreshing) 0f else 12.dp.toPx() * pull
            val body = Path().apply {
                moveTo(p.x - r, p.y)
                cubicTo(p.x - r, p.y - r * 1.32f, p.x + r, p.y - r * 1.32f, p.x + r, p.y)
                cubicTo(p.x + r, p.y + r, p.x + r * 0.28f, p.y + r, p.x, p.y + r + stretch)
                cubicTo(p.x - r * 0.28f, p.y + r, p.x - r, p.y + r, p.x - r, p.y)
                close()
            }
            drawPath(body, if (glass) Color(0x557F7ACB) else SakugaPaper)
            drawPath(body, if (glass) Color.White.copy(alpha = 0.72f) else SakugaInk, style = Stroke(1.7.dp.toPx()))
            if (glass) drawArc(Color.White.copy(alpha = 0.55f), 205f, 110f, false,
                topLeft = Offset(p.x-r*0.81f,p.y-r*0.81f), size = Size(r*1.62f,r*1.62f),
                style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
            val ar = r * 0.49f
            drawArc(ink, rotation - 80f, 275f, false, topLeft = Offset(p.x-ar,p.y-ar),
                size = Size(ar*2,ar*2), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            val theta = (rotation + 195f) * PI.toFloat() / 180f
            val tip = Offset(p.x + cos(theta)*ar, p.y + sin(theta)*ar)
            val tangent = Offset(-sin(theta), cos(theta))
            val normal = Offset(cos(theta), sin(theta))
            drawPath(Path().apply {
                moveTo(tip.x,tip.y)
                lineTo(tip.x-tangent.x*5.dp.toPx()+normal.x*3.dp.toPx(),tip.y-tangent.y*5.dp.toPx()+normal.y*3.dp.toPx())
                lineTo(tip.x-tangent.x*5.dp.toPx()-normal.x*3.dp.toPx(),tip.y-tangent.y*5.dp.toPx()-normal.y*3.dp.toPx())
                close()
            }, ink)
            if (splash > 0f) {
                // Actual refresh completion, not a fake timer. Eight two-tone liquid
                // plumes spread away from the returning lens and break into droplets.
                for (i in 0 until 8) {
                    val a = (i * 45f - 90f) * PI.toFloat()/180f
                    val u = Offset(cos(a), sin(a))
                    val v = Offset(-u.y, u.x)
                    val root = p + u * (r * 0.8f)
                    val tip = p + u * (r + (10f + 16f*splash).dp.toPx())
                    val width = (3f + 3f*splash).dp.toPx()
                    val plume = Path().apply {
                        moveTo((root-v*width).x,(root-v*width).y)
                        quadraticBezierTo((tip+v*width).x,(tip+v*width).y,tip.x,tip.y)
                        quadraticBezierTo((root+v*width).x,(root+v*width).y,root.x,root.y)
                        close()
                    }
                    drawPath(plume, SakugaLilac.copy(alpha=splash*0.85f))
                    drawCircle(SakugaPaper.copy(alpha=splash), 2.dp.toPx(), tip+u*5.dp.toPx())
                }
            }
            for(i in 0 until 5) {
                val a = (i * 72f + rotation*0.35f) * PI.toFloat()/180f
                val dist = r*(1.17f + 0.10f*fx)
                val dot = Offset(p.x+cos(a)*dist,p.y+sin(a)*dist)
                drawCircle(SakugaLilac.copy(alpha = if (refreshing) 0.7f else pull), (1.2f+i%2).dp.toPx(),dot)
            }
        }
    }
}
