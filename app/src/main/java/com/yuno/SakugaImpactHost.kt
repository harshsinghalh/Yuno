package com.yuno

import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val LocalSakugaImpact = staticCompositionLocalOf<SakugaImpactBus?> { null }

/**
 * One decorative drawing layer over the activity, independent of a control's clip.
 * Max six simultaneous cuts. New hits evict old ones, and no idle frame clock.
 * Modal windows have a different view root and keep their local feedback.
 */
internal class SakugaImpactBus(private val scope: CoroutineScope, val view: View) {
    internal class Hit(val rect: Rect, val kind: SakugaDesign.Effect, val direction:Int,
                       val strength:Float, val word:String?) {
        val t=Animatable(0f)
    }
    val hits=mutableStateListOf<Hit>()
    fun emit(rect:Rect,kind:SakugaDesign.Effect,direction:Int,strength:Float,word:Boolean) {
        if(strength<=0f || !rect.width.isFinite() || !rect.height.isFinite() ||
            rect.width<=0f || rect.height<=0f) return
        while(hits.size>=6) hits.removeAt(0)
        val label=if(!word) null else when(kind) {
            SakugaDesign.Effect.Seek -> "SWISH!"
            SakugaDesign.Effect.Navigation -> "SKID!"
            SakugaDesign.Effect.Copy -> "SNAP!"
            SakugaDesign.Effect.Menu -> "SLASH!"
            else -> "POP!"
        }
        val hit=Hit(rect,kind,direction,strength,label)
        hits.add(hit)
        scope.launch {
            try { hit.t.animateTo(1f,tween((370*strength).toInt().coerceIn(180,520),easing=LinearEasing)) }
            finally { hits.remove(hit) }
        }
    }
}

@Composable
internal fun SakugaImpactHost(content:@Composable ()->Unit) {
    val scope=rememberCoroutineScope()
    val view=LocalView.current
    val bus=remember(scope,view){SakugaImpactBus(scope,view)}
    val reduced=rememberReducedMotion()
    val level=SakugaDesign.level
    val lettering=SakugaDesign.enabled(SakugaDesign.Effect.Lettering)
    LaunchedEffect(reduced,level,lettering) {
        if(reduced || level==SakugaDesign.Level.Minimal || !lettering) bus.hits.clear()
    }
    val paint=remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC)
            textAlign=Paint.Align.CENTER
            strokeJoin=Paint.Join.ROUND
        }
    }
    CompositionLocalProvider(LocalSakugaImpact provides bus) {
        Box(Modifier.fillMaxSize()) {
            content()
            Canvas(Modifier.matchParentSize()) {
                // Read animation progress in draw only. Does not remeasure the page.
                for(hit in bus.hits) drawImpact(hit,paint)
            }
        }
    }
}

private fun DrawScope.drawImpact(hit:SakugaImpactBus.Hit,paint:Paint) {
    val t=hit.t.value.coerceIn(0f,1f)
    if(t>=1f) return
    val origin=hit.rect.center
    val r=minOf(hit.rect.width,hit.rect.height).coerceIn(12.dp.toPx(),72.dp.toPx())*.42f
    val travel=(1f-(1f-t)*(1f-t))*23.dp.toPx()*hit.strength
    val life=(1f-t).coerceIn(0f,1f)
    val ink=SakugaInk
    if(hit.kind==SakugaDesign.Effect.Seek) {
        val d=if(hit.direction<0) -1f else 1f
        for(i in -2..2) {
            val y=origin.y+i*5.dp.toPx()
            val x=origin.x+d*(r+travel)
            val tail=x-d*(17f-2f*kotlin.math.abs(i)).dp.toPx()*life
            drawLine(ink,Offset(tail,y),Offset(x,y),strokeWidth=3.dp.toPx()*life,cap=StrokeCap.Round)
            drawLine(SakugaLilac,Offset(tail,y),Offset(x,y),strokeWidth=1.5.dp.toPx()*life,cap=StrokeCap.Round)
        }
    } else {
        for(i in 0..7) {
            val a=i*PI.toFloat()/4f+.18f
            val u=Offset(cos(a),sin(a))
            val v=Offset(-u.y,u.x)
            val root=origin+u*(r+travel*.85f)
            val tip=root+u*(if(i%2==0) 13.dp.toPx() else 8.dp.toPx())*life
            val spread=v*3.dp.toPx()*life
            val wedge=Path().apply {
                moveTo((root-spread).x,(root-spread).y)
                lineTo(tip.x,tip.y)
                lineTo((root+spread).x,(root+spread).y)
                close()
            }
            drawPath(wedge,if(i%3==0) SakugaPink else SakugaLilac)
            drawPath(wedge,ink,style=Stroke(0.85.dp.toPx()*life))
        }
        for(i in 0..2) {
            val a=(i*120+28)*PI.toFloat()/180f
            val u=Offset(cos(a),sin(a))
            val at=origin+u*(r+travel)
            val puff=(6.dp.toPx()*life).coerceAtLeast(0f)
            drawCircle(ink,puff,at)
            drawCircle(SakugaLilac,puff*.83f,at)
            drawCircle(SakugaPaper,puff*.6f,at-Offset(puff*.16f,puff*.20f))
        }
    }
    // One short English word per cut; no Japanese glyphs, no content required for use.
    val word=hit.word?:return
    val scale=if(t<.18f) .72f+1.75f*t else if(t<.62f) 1f else (1f-t)/.38f
    if(scale<.12f) return
    paint.textSize=18.sp.toPx()*scale
    val margin=paint.measureText(word)/2f+5.dp.toPx()
    val x=(origin.x+r*.38f).coerceIn(margin,(size.width-margin).coerceAtLeast(margin))
    val above=origin.y-r-11.dp.toPx()
    val y=(if(above<36.dp.toPx()) origin.y+r+22.dp.toPx() else above)
        .coerceIn(24.dp.toPx(),(size.height-16.dp.toPx()).coerceAtLeast(24.dp.toPx()))
    drawIntoCanvas { canvas ->
        val native=canvas.nativeCanvas
        native.save()
        native.rotate(-11f,x,y)
        paint.style=Paint.Style.STROKE
        paint.strokeWidth=3.dp.toPx()*scale
        paint.color=ink.toArgb()
        native.drawText(word,x+2.dp.toPx(),y+2.dp.toPx(),paint)
        paint.style=Paint.Style.FILL
        paint.color=SakugaLilac.toArgb()
        native.drawText(word,x+2.dp.toPx(),y+2.dp.toPx(),paint)
        paint.style=Paint.Style.STROKE
        paint.color=ink.toArgb()
        native.drawText(word,x,y,paint)
        paint.style=Paint.Style.FILL
        paint.color=SakugaPaper.toArgb()
        native.drawText(word,x,y,paint)
        native.restore()
    }
}
