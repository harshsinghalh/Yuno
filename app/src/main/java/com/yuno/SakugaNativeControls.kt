package com.yuno

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Native adaptations of the pinned Sakuga VFX component specifications.
 * Effects are decorations of real state; they never perform the action or
 * generate a second callback. No WebView, demo timers or external JS.
 */
@Composable
internal fun Modifier.sakugaInkSurface(shape: Shape): Modifier {
    val c = MaterialTheme.colorScheme
    val width = SakugaDesign.outlineWidth
    return drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        translate(2.5.dp.toPx(), 3.dp.toPx()) { drawOutline(outline, SakugaLilac.copy(alpha=0.82f)) }
    }.background(c.surface, shape).border(width, c.outline, shape)
}

@Composable
private fun motionEnabled(effect: SakugaDesign.Effect): Boolean =
    !rememberReducedMotion() && SakugaDesign.strength(effect) > 0f

private fun DrawScope.crystalBurst(origin: Offset, radius: Float, life: Float, count: Int = 6) {
    if (life <= 0f) return
    for (i in 0 until count) {
        val a = i * (2f*PI.toFloat()/count) + 0.35f
        val u = Offset(cos(a),sin(a))
        val v = Offset(-u.y,u.x)
        val p = origin+u*(radius+(1f-life)*11.dp.toPx())
        val tip=p+u*(if(i%2==0) 5.dp.toPx() else 3.dp.toPx())
        drawPath(Path().apply {
            moveTo((p-v*1.6.dp.toPx()).x,(p-v*1.6.dp.toPx()).y)
            lineTo(tip.x,tip.y)
            lineTo((p+v*1.6.dp.toPx()).x,(p+v*1.6.dp.toPx()).y)
            close()
        }, if(i%3==0) SakugaPink.copy(alpha=life) else SakugaLilac.copy(alpha=life))
    }
}

/** Checkbox: swinging crescents, traced check, crystalline hit; radio: spring dot and fan. */
@Composable
internal fun SakugaSelectionMark(checked: Boolean, radio: Boolean = false, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val effect = if (radio) SakugaDesign.Effect.Radio else SakugaDesign.Effect.Checkbox
    val animate = motionEnabled(effect)
    val glass = LocalLiquidGlassEnabled.current
    var previous by remember { mutableStateOf(checked) }
    val burst = remember { Animatable(0f) }
    val check by animateFloatAsState(if(checked) 1f else 0f,
        if (!animate) snap() else tween(if(checked) 210 else 120), label="sakugaCheckTrace")
    val dot by animateFloatAsState(if(checked) 1f else 0f,
        if (!animate) snap() else spring(dampingRatio=0.52f,stiffness=680f),label="sakugaRadioDot")
    LaunchedEffect(checked,animate) {
        val changed=previous!=checked
        previous=checked
        if(changed && animate) {
            burst.snapTo(1f)
            burst.animateTo(0f,tween(if(checked) 340 else 170))
        } else burst.snapTo(0f)
    }
    Canvas(modifier.size(28.dp)) {
        val r=size.minDimension*0.36f
        val top=center-Offset(r,r)
        val box=Size(r*2,r*2)
        val line=if(glass) 1.15.dp.toPx() else 1.8.dp.toPx()
        val selected=c.primary
        val paper=if(checked) selected else c.surfaceContainerHighest
        if(radio) {
            drawCircle(c.surfaceContainerHighest,r,center)
            drawCircle(if(checked) selected else c.outline,r,center,style=Stroke(line))
            drawCircle(selected, r*0.59f*dot.coerceIn(0f,1.25f),center)
        } else {
            val cr=CornerRadius(5.dp.toPx())
            if(!glass) drawRoundRect(SakugaLilac.copy(alpha=0.76f),top+Offset(2.dp.toPx(),2.dp.toPx()),box,cr)
            drawRoundRect(paper,top,box,cr)
            drawRoundRect(if(checked) selected else c.outline,top,box,cr,style=Stroke(line))
            val a=center+Offset(-r*0.50f,0f)
            val b=center+Offset(-r*0.12f,r*0.37f)
            val d=center+Offset(r*0.57f,-r*0.42f)
            val f=check.coerceIn(0f,1f)
            if(f>0f) {
                val path=Path().apply {
                    moveTo(a.x,a.y)
                    if(f<0.4f) {
                        val k=f/0.4f
                        lineTo(a.x+(b.x-a.x)*k,a.y+(b.y-a.y)*k)
                    } else {
                        lineTo(b.x,b.y)
                        val k=(f-0.4f)/0.6f
                        lineTo(b.x+(d.x-b.x)*k,b.y+(d.y-b.y)*k)
                    }
                }
                drawPath(path,c.onPrimary,style=Stroke(2.2.dp.toPx(),cap=StrokeCap.Round))
            }
        }
        val life=burst.value
        if(life>0f && animate) {
            val cr=r+(1f-life)*9.dp.toPx()
            if(checked && !radio) {
                drawArc(SakugaLilac.copy(alpha=life), -90f+(1f-life)*175f,105f,false,
                    topLeft=center-Offset(cr,cr),size=Size(cr*2,cr*2),style=Stroke(2.2.dp.toPx(),cap=StrokeCap.Round))
                drawArc(SakugaPink.copy(alpha=life), 90f+(1f-life)*175f,85f,false,
                    topLeft=center-Offset(cr,cr),size=Size(cr*2,cr*2),style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
            }
            if(checked) crystalBurst(center,r,life,if(radio) 5 else 7)
            val puff=2.5.dp.toPx()*(1f+1f-life)
            drawCircle(SakugaLilac.copy(alpha=life*0.55f),puff,center+Offset(cr,cr*0.36f))
            drawCircle(SakugaLilac.copy(alpha=life*0.55f),puff,center-Offset(cr,cr*0.36f))
        }
    }
}

@Composable
internal fun SakugaSelectionRow(label: String, checked: Boolean, radio: Boolean = false,
                                 modifier: Modifier=Modifier, onSelect: () -> Unit) {
    val action=if(radio) Modifier.selectable(checked,role=Role.RadioButton,onClick=onSelect)
        else Modifier.toggleable(checked,role=Role.Checkbox,onValueChange={onSelect()})
    Row(modifier.fillMaxWidth().then(action).heightIn(min=48.dp).padding(horizontal=16.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        SakugaSelectionMark(checked,radio)
        Spacer(Modifier.width(12.dp))
        Text(label,color=MaterialTheme.colorScheme.onSurface,fontSize=16.sp)
    }
}

/** The toast is a message, not necessarily success: no misleading checkmark on errors. */
@Composable
internal fun SakugaNotice(message: String?, modifier: Modifier=Modifier) {
    val animate=motionEnabled(SakugaDesign.Effect.Toast)
    val c=MaterialTheme.colorScheme
    var last by remember { mutableStateOf(message) }
    val arrival=remember { Animatable(if(message!=null) 0f else 1f) }
    val visibility by animateFloatAsState(if(message!=null) 1f else 0f,
        if(animate) tween(if(message!=null) 100 else 180) else snap(),label="noticeVisibility")
    LaunchedEffect(message,animate) {
        if(message!=null) {
            last=message
            if(animate) { arrival.snapTo(0f); arrival.animateTo(1f,tween(380,easing=Motion.Emphasized)) }
            else arrival.snapTo(1f)
        }
    }
    val shown=message?:last?:return
    if(message==null && visibility<=0f) return
    val shape=RoundedCornerShape(14.dp)
    Box(modifier.graphicsLayer {
        val t=if(animate) arrival.value.coerceIn(0f,1f) else 1f
        alpha=visibility.coerceIn(0f,1f)
        translationX=-(1f-t)*72.dp.toPx()
        scaleX=(1f+(1f-t)*0.32f)*(0.86f+0.14f*visibility)
        scaleY=(0.78f+0.22f*t)*(0.86f+0.14f*visibility)
    }.drawWithContent {
        drawContent()
        val life=(1f-arrival.value).coerceIn(0f,1f)
        if(animate&&life>0f) {
            for(i in 0..2) {
                val y=size.height*(0.25f+i*0.23f)
                drawLine(SakugaLilac.copy(alpha=life),Offset(-14.dp.toPx(),y),Offset(3.dp.toPx(),y),
                    strokeWidth=(1.5f+i*0.25f).dp.toPx(),cap=StrokeCap.Round)
                drawCircle(SakugaLilac.copy(alpha=life*0.5f),(3f+i).dp.toPx(),Offset((i*5).dp.toPx(),size.height))
            }
        }
    }.then(if(LocalLiquidGlassEnabled.current) Modifier.lightweightLiquidGlass(shape,c.inverseSurface)
        .background(c.inverseSurface.copy(alpha=0.85f),shape) else Modifier.sakugaInkSurface(shape))
        .semantics { liveRegion=LiveRegionMode.Polite }
        .padding(horizontal=18.dp,vertical=11.dp)) {
        Text(shown,color=if(LocalLiquidGlassEnabled.current) c.inverseOnSurface else c.onSurface,
            fontWeight=FontWeight.Bold,fontSize=13.sp)
    }
}

/** Retains Material's real modal window, focus trap and dismiss semantics. */
@Composable
internal fun Modifier.sakugaDialogMotion(): Modifier {
    val animate=motionEnabled(SakugaDesign.Effect.Dialog)
    val t=remember { Animatable(if(animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if(animate) { t.snapTo(0f); t.animateTo(1f,spring(dampingRatio=0.64f,stiffness=500f)) }
        else t.snapTo(1f)
    }
    return graphicsLayer {
        val q=t.value
        alpha=(q*3f).coerceIn(0f,1f)
        translationY=(q-1f)*72.dp.toPx()
        scaleX=(0.85f+0.15f*q).coerceAtMost(1.08f)
        scaleY=(0.70f+0.30f*q).coerceAtMost(1.12f)
    }.drawWithContent {
        drawContent()
        if(animate) {
            val life=(1f-t.value).coerceIn(0f,1f)
            for(i in 0..5) {
                val at=Offset(size.width*(0.10f+i*0.16f),size.height-(1f-life)*5.dp.toPx())
                drawCircle(SakugaLilac.copy(alpha=life*0.65f),(4f+i%3*2f).dp.toPx(),at)
            }
        }
    }
}

/** Spinner represents real loading; no artificial percent or completion. */
@Composable
internal fun SakugaLoading(color: Color, strokeWidth: androidx.compose.ui.unit.Dp, modifier: Modifier=Modifier) {
    val animate=motionEnabled(SakugaDesign.Effect.Progress)
    val angle=if(animate) {
        val clock=rememberInfiniteTransition(label="sakugaLoading")
        val phase by clock.animateFloat(0f,360f,infiniteRepeatable(tween(960,easing=LinearEasing),RepeatMode.Restart),label="loadingAngle")
        phase
    } else 0f
    Canvas(modifier.semantics { progressBarRangeInfo=ProgressBarRangeInfo.Indeterminate }) {
        val r=size.minDimension*0.36f
        val top=center-Offset(r,r)
        val extent=Size(r*2,r*2)
        drawCircle(color.copy(alpha=0.22f),r,center,style=Stroke(strokeWidth.toPx()))
        drawArc(color,angle,245f,false,top,extent,style=Stroke(strokeWidth.toPx(),cap=StrokeCap.Round))
        if(animate) {
            val a=(angle+245f)*PI.toFloat()/180f
            val at=center+Offset(cos(a)*r,sin(a)*r)
            drawCircle(SakugaLilac,r*0.19f,at)
            drawCircle(SakugaLilac.copy(alpha=0.60f),r*0.12f,at+Offset(-sin(a),cos(a))*r*0.27f)
        }
    }
}

/** Determinate, driven by bytes downloaded, not a looping demonstration. */
@Composable
internal fun SakugaProgress(progress: Float, modifier: Modifier=Modifier) {
    val value=if(progress.isFinite()) progress.coerceIn(0f,1f) else 0f
    val animate=motionEnabled(SakugaDesign.Effect.Progress)
    val c=MaterialTheme.colorScheme
    val shown by animateFloatAsState(value,if(animate) tween(180) else snap(),label="sakugaRealProgress")
    val done=remember { Animatable(0f) }
    var previous by remember { mutableStateOf(value) }
    LaunchedEffect(value>=1f,animate) {
        if(animate && value>=1f && previous<1f) {
            done.snapTo(1f);done.animateTo(0f,tween(500))
        } else done.snapTo(0f)
        previous=value
    }
    Canvas(modifier.fillMaxWidth().height(24.dp).semantics { progressBarRangeInfo=ProgressBarRangeInfo(value,0f..1f) }) {
        val h=6.dp.toPx()
        val y=center.y-h/2f
        val x=size.width*shown.coerceIn(0f,1f)
        drawRoundRect(c.surfaceContainerHighest,Offset(0f,y),Size(size.width,h),CornerRadius(h/2f))
        if(x>0f) drawRoundRect(c.primary,Offset(0f,y),Size(x,h),CornerRadius(h/2f))
        if(animate&&shown>0f&&shown<1f) {
            for(i in 0..3) {
                val px=(x-i*3.dp.toPx()).coerceIn(0f,size.width)
                drawCircle(SakugaLilac.copy(alpha=0.85f),(3.5f-i*0.5f).dp.toPx(),Offset(px,y-2.dp.toPx()-i%2*2.dp.toPx()))
            }
        }
        if(done.value>0f) crystalBurst(Offset(x.coerceIn(8.dp.toPx(),(size.width-8.dp.toPx()).coerceAtLeast(8.dp.toPx())),center.y),5.dp.toPx(),done.value)
    }
}

/** Copy action is bound to the actual platform clipboard, with no automatic writes. */
@Composable
internal fun SakugaCopyRow(value: String, modifier: Modifier=Modifier) {
    val context=LocalContext.current
    val animate=motionEnabled(SakugaDesign.Effect.Copy)
    val c=MaterialTheme.colorScheme
    val burst=remember { Animatable(0f) }
    var sequence by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(sequence,animate) {
        if(sequence==0) return@LaunchedEffect
        if(animate&&copied==true) {burst.snapTo(1f);burst.animateTo(0f,tween(340))}
        else burst.snapTo(0f)
        delay(1000)
        copied=null
    }
    Row(modifier.fillMaxWidth().heightIn(min=48.dp).clickable(role=Role.Button) {
        copied=runCatching {
            requireNotNull(context.getSystemService(ClipboardManager::class.java)).setPrimaryClip(ClipData.newPlainText("Video link",value))
        }.isSuccess
        sequence++
    }.padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Canvas(Modifier.size(32.dp)) {
            val p=burst.value
            val w=13.dp.toPx()
            val h=15.dp.toPx()
            val top=center-Offset(w/2f,h/2f)
            val ink=if(p>0.9f) c.primary else c.onSurface
            drawRoundRect(ink,top-Offset(3.dp.toPx(),3.dp.toPx()),Size(w,h),CornerRadius(3.dp.toPx()),style=Stroke(1.5.dp.toPx()))
            drawRoundRect(c.surface,top+Offset(2.dp.toPx(),2.dp.toPx()),Size(w,h),CornerRadius(3.dp.toPx()))
            drawRoundRect(ink,top+Offset(2.dp.toPx(),2.dp.toPx()),Size(w,h),CornerRadius(3.dp.toPx()),style=Stroke(1.5.dp.toPx()))
            if(animate&&p>0f) {
                crystalBurst(center,w*0.6f,p,8)
                if(p>0.88f) {
                    drawLine(SakugaPink,center-Offset(w,w),center+Offset(w,w),strokeWidth=2.5.dp.toPx())
                    drawLine(SakugaPaper,center+Offset(w,-w),center+Offset(-w,w),strokeWidth=2.dp.toPx())
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(when(copied){true->"Copied";false->"Copy failed";null->"Copy link"},fontSize=16.sp,color=c.onSurface,
            modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    }
}

/** Stepper echoes the actual speed digit, never changes the underlying speed. */
@Composable
internal fun SakugaNumericReadout(value: Float, label: String, style: TextStyle, modifier: Modifier=Modifier) {
    val animate=motionEnabled(SakugaDesign.Effect.Stepper)
    val trail=remember { Animatable(0f) }
    var previous by remember { mutableStateOf(value) }
    var direction by remember { mutableStateOf(1f) }
    LaunchedEffect(label,animate) {
        val changed=value!=previous
        if(changed) direction=if(value>=previous) 1f else -1f
        previous=value
        if(changed&&animate){trail.snapTo(1f);trail.animateTo(0f,tween(200))}
        else trail.snapTo(0f)
    }
    Box(modifier) {
        if(animate&&trail.value>0f) {
            for(i in 2 downTo 1) Text(label,style=style.copy(color=SakugaLilac.copy(alpha=trail.value*(0.30f/i))),
                modifier=Modifier.clearAndSetSemantics{}.graphicsLayer {translationY=direction*i*5.dp.toPx()*trail.value})
        }
        Text(label,style=style,modifier=Modifier.graphicsLayer {translationY=if(animate) -direction*trail.value*3.dp.toPx() else 0f})
    }
}

/** A speed ruler is Yuno's real analogue of the overdrive dial. */
internal fun DrawScope.sakugaRulerEnergy(value: Float, strength: Float, enabled: Boolean) {
    if(!enabled || strength<=0f) return
    val energy=((value-1f)/2f).coerceIn(0f,1f)
    if(energy<=0f) return
    val x=size.width/2f
    val y=4.dp.toPx()
    val span=(20f+energy*42f).dp.toPx()
    drawArc(SakugaPink.copy(alpha=energy*0.8f),200f,140f*energy,false,
        topLeft=Offset(x-span/2f,y),size=Size(span,34.dp.toPx()),style=Stroke(1.7.dp.toPx(),cap=StrokeCap.Round))
    if(energy>0.65f) for(i in 0..3) {
        val dx=(8f+i*5f).dp.toPx()
        val p=Offset(x+if(i%2==0) dx else -dx,y+(i*3).dp.toPx())
        drawLine(SakugaLilac.copy(alpha=energy),p,p+Offset(3.dp.toPx(),-3.dp.toPx()),strokeWidth=1.2.dp.toPx())
    }
}
