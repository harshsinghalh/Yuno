package com.yuno

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun gestureMotion(effect: SakugaDesign.Effect): Boolean =
    !rememberReducedMotion() && SakugaDesign.strength(effect) > 0f

// Two-tone tapered ink, not a generic alpha pulse. All drawing is decorative:
// never consumes pointer input or delays the production action.
private fun DrawScope.windRibbon(a: Offset, b: Offset, width: Float, bend: Float) {
    if (width <= 0.1f) return
    val mid = (a+b)*0.5f + Offset(bend,0f)
    val path = Path().apply {
        moveTo(a.x,a.y)
        quadraticBezierTo(mid.x+width,mid.y,b.x,b.y)
        quadraticBezierTo(mid.x-width,mid.y,a.x,a.y)
        close()
    }
    drawPath(path,SakugaLilac)
    drawPath(path,SakugaInk,style=Stroke(0.75.dp.toPx()))
    drawLine(SakugaPaper,a+(mid-a)*0.35f,mid,strokeWidth=(width*0.35f).coerceAtLeast(0.75f),cap=StrokeCap.Round)
}

@Composable
internal fun Modifier.sakugaComposerTrail(pulse: Int, caret: () -> Offset?): Modifier {
    val enabled = gestureMotion(SakugaDesign.Effect.Composer)
    val fx = remember { Animatable(0f) }
    LaunchedEffect(pulse,enabled) {
        if (!enabled || pulse == 0) fx.snapTo(0f) else {
            fx.snapTo(1f)
            fx.animateTo(0f,tween(260))
        }
    }
    return drawWithContent {
        drawContent()
        val origin = caret() ?: return@drawWithContent
        val life = fx.value
        if (!enabled || life <= 0f) return@drawWithContent
        for(i in 0..5) {
            val angle = -PI.toFloat()/2f + (i-2.5f)*0.38f
            val dir = Offset(cos(angle),sin(angle))
            val at = origin + dir*(3.dp.toPx()+(1f-life)*16.dp.toPx())
            val r = 2.4.dp.toPx()*life
            val p = Path().apply {
                moveTo(at.x,at.y-r*1.5f)
                lineTo(at.x+r,at.y)
                lineTo(at.x,at.y+r*1.5f)
                lineTo(at.x-r,at.y)
                close()
            }
            drawPath(p,if(i%3==0) SakugaPink else SakugaPaper)
            drawPath(p,SakugaInk,style=Stroke(0.6.dp.toPx()))
        }
    }
}

@Composable
internal fun Modifier.sakugaSendLaunch(pulse: Int): Modifier {
    val enabled = gestureMotion(SakugaDesign.Effect.Composer)
    val fx = remember { Animatable(0f) }
    LaunchedEffect(pulse,enabled) {
        if (!enabled || pulse == 0) fx.snapTo(0f) else {
            fx.snapTo(1f)
            fx.animateTo(0f,tween(430))
        }
    }
    return drawWithContent {
        drawContent()
        val life = fx.value
        if (!enabled || life <= 0f) return@drawWithContent
        for(i in -2..2) {
            val x = center.x+i*4.dp.toPx()
            windRibbon(Offset(x,size.height*0.7f),Offset(x+i*3.dp.toPx(),size.height+28.dp.toPx()*(1f-life)),3.dp.toPx()*life,i*2.dp.toPx())
        }
        val radius=8.dp.toPx()+(1f-life)*18.dp.toPx()
        drawOval(SakugaPink,topLeft=Offset(center.x-radius,size.height-radius*0.3f),size=Size(radius*2,radius*0.6f),style=Stroke(2.dp.toPx()*life))
    }
}

@Composable
internal fun SakugaFold(visible: Boolean, content: @Composable () -> Unit) {
    val enabled = gestureMotion(SakugaDesign.Effect.Accordion)
    val fx = remember { Animatable(0f) }
    LaunchedEffect(visible,enabled) {
        if (enabled) {
            fx.snapTo(1f)
            fx.animateTo(0f,tween(320))
        } else fx.snapTo(0f)
    }
    AnimatedVisibility(
        visible=visible,
        enter=if(enabled) expandVertically(animationSpec=spring(dampingRatio=0.72f,stiffness=510f)) else EnterTransition.None,
        exit=if(enabled) shrinkVertically(animationSpec=tween(170)) else ExitTransition.None
    ) {
        Box(Modifier.drawWithContent {
            drawContent()
            if (!enabled || fx.value<=0f) return@drawWithContent
            val life=fx.value
            val y=(1f-life)*size.height
            windRibbon(Offset(0f,0f),Offset(18.dp.toPx(),y),5.dp.toPx()*life,10.dp.toPx())
            windRibbon(Offset(size.width,0f),Offset(size.width-18.dp.toPx(),y),5.dp.toPx()*life,-10.dp.toPx())
        }) { content() }
    }
}

@Composable
internal fun Modifier.sakugaSwipeTrail(offset: () -> Float): Modifier {
    val enabled = gestureMotion(SakugaDesign.Effect.Swipe)
    return drawWithContent {
        drawContent()
        if (!enabled) return@drawWithContent
        val v=offset().coerceIn(-0.5f,0.5f)
        val strength=(abs(v)*2f).coerceIn(0f,1f)
        if(strength<0.04f) return@drawWithContent
        val sign=if(v>=0f) 1f else -1f
        for(side in listOf(-1f,1f)) for(i in 0..4) {
            val x=if(side<0f) (5+i*4).dp.toPx() else size.width-(5+i*4).dp.toPx()
            val y=size.height*(0.13f+i*0.17f)
            windRibbon(Offset(x,y),Offset(x+side*4.dp.toPx(),y+sign*(18+i*5).dp.toPx()*strength),2.5.dp.toPx()*strength,side*3.dp.toPx())
        }
    }
}

@Composable
internal fun Modifier.sakugaHoldAura(): Modifier {
    val enabled = gestureMotion(SakugaDesign.Effect.Hold)
    val fx=remember { Animatable(0f) }
    LaunchedEffect(enabled) {
        if(enabled) { fx.snapTo(1f); fx.animateTo(0f,tween(420)) }
        else fx.snapTo(0f)
    }
    return drawWithContent {
        drawContent()
        val life=fx.value
        if(!enabled || life<=0f) return@drawWithContent
        for(i in 0..9) {
            val a=i*PI.toFloat()/5f
            val u=Offset(cos(a),sin(a))
            val r=size.width*0.5f+(1f-life)*16.dp.toPx()
            drawLine(if(i%3==0) SakugaPink else SakugaLilac,center+u*r,center+u*(r+9.dp.toPx()*life),strokeWidth=2.dp.toPx()*life,cap=StrokeCap.Round)
        }
    }
}

@Composable
internal fun Modifier.sakugaCommandFocus(focused:Boolean):Modifier {
    val enabled=gestureMotion(SakugaDesign.Effect.Command)
    val fx=remember { Animatable(0f) }
    LaunchedEffect(focused,enabled) {
        if(focused&&enabled) {fx.snapTo(1f);fx.animateTo(0f,tween(250))}
        else fx.snapTo(0f)
    }
    return drawWithContent {
        drawContent()
        if(!enabled || fx.value<=0f) return@drawWithContent
        val w=fx.value*9.dp.toPx()
        for(i in 0..3) {
            val y=size.height*(i+1)/5f
            drawLine(SakugaPink,Offset(-w,y-w*0.5f),Offset(0f,y),1.5.dp.toPx()*fx.value,cap=StrokeCap.Round)
            drawLine(SakugaLilac,Offset(size.width+w,y+w*0.5f),Offset(size.width,y),1.5.dp.toPx()*fx.value,cap=StrokeCap.Round)
        }
    }
}

internal fun DrawScope.sakugaPopoverRim(progress: Float, opening: Boolean) {
    val p=progress.coerceIn(0f,1f)
    val life=(sin(p*PI.toFloat())).coerceIn(0f,1f)
    if(life<0.02f) return
    val y=if(opening) size.height*p else size.height*(1f-p)
    for(i in 0..4) {
        val x=size.width*(i+0.5f)/5
        val r=(4+i%2*3).dp.toPx()*life
        drawCircle(SakugaPaper,r,Offset(x,y))
        drawCircle(SakugaLilac,r,Offset(x,y),style=Stroke(1.dp.toPx()))
    }
}

@Composable
internal fun Modifier.sakugaStackTrail(slide:()->Float):Modifier {
    val enabled=gestureMotion(SakugaDesign.Effect.Notify)
    return drawWithContent {
        drawContent()
        val p=slide().coerceIn(0f,1f)
        val life=sin(p*PI.toFloat()).coerceIn(0f,1f)
        if(!enabled || life<0.02f) return@drawWithContent
        for(i in 0..4) {
            val y=size.height*(i+1)/6
            windRibbon(Offset(-30.dp.toPx()*p,y+6.dp.toPx()),Offset(16.dp.toPx(),y),4.dp.toPx()*life,-8.dp.toPx())
        }
    }
}
