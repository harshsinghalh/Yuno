package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/**
 * Native Mecha-Lock Sortable adapted from Sakuga sortable/sortable.js.
 * The 48dp row + 10dp slot, direct handle tracking, -4.5deg lift,
 * sibling displacement and hot-pink target brackets operate on the real
 * persisted tab order. No gallery-only drag simulation.
 */
@Composable
internal fun SakugaSortableNavigation() {
    val items = TabLayoutSetting.ordered()
    val density = LocalDensity.current
    val view = LocalView.current
    val motion = SakugaAppearance.effectsEnabled && !rememberReducedMotion()
    val glass = SakugaAppearance.style == SakugaAppearance.Style.Glass
    val dark = isDarkTheme()
    val shape = RoundedCornerShape(12.dp)
    val ink = if(glass && dark) Color.White else Color(0xFF1D1A4A)
    val card = if(glass) { if(dark) Color(0xC0364568) else Color(0xC9F2F5FF) } else Color.White
    val line = if(glass)Color(0xB0B8B3FF) else Color(0xFF1D1A4A)
    val step = with(density){58.dp.toPx()}
    var dragging by remember { mutableStateOf<Tab?>(null) }
    var dy by remember { mutableFloatStateOf(0f) }
    var dx by remember { mutableFloatStateOf(0f) }
    var tilt by remember { mutableFloatStateOf(0f) }
    var lockSlot by remember { mutableIntStateOf(-1) }
    var lockCount by remember { mutableIntStateOf(0) }
    val lockFx = remember { Animatable(0f) }
    val from = dragging?.let { items.indexOf(it) } ?: -1
    val target = if(from>=0) (from+dy/step).roundToInt().coerceIn(items.indices) else -1
    val currentItems by rememberUpdatedState(items)
    LaunchedEffect(lockCount,motion){
        if(lockCount>0&&motion){
            lockFx.snapTo(1f)
            lockFx.animateTo(0f,tween(520))
        } else lockFx.snapTo(0f)
    }
    Box(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp).height((58*items.size+8).dp)) {
        if(dragging!=null&&target>=0) Canvas(Modifier.matchParentSize().zIndex(4f)){
            val y=target*step
            val h=48.dp.toPx()
            val a=12.dp.toPx(); val s=2.6.dp.toPx()
            val c=Color(0xFFFF5FA8)
            val x0=1.dp.toPx();val x1=size.width-1.dp.toPx()
            for(side in listOf(-1,1)){
                val x=if(side<0)x0 else x1
                val d=if(side<0)1f else -1f
                drawLine(c,Offset(x,y),Offset(x+d*a,y),s)
                drawLine(c,Offset(x,y),Offset(x,y+a),s)
                drawLine(c,Offset(x,y+h),Offset(x+d*a,y+h),s)
                drawLine(c,Offset(x,y+h),Offset(x,y+h-a),s)
            }
        }
        items.forEachIndexed { index, tab -> key(tab) {
            val active = dragging == tab
            val sibling = when {
                from>=0 && target>from && index>from && index<=target -> -1
                from>=0 && target<from && index>=target && index<from -> 1
                else -> 0
            }
            val y by animateFloatAsState(
                if(active) index*step+dy else (index+sibling)*step,
                animationSpec=if(active||!motion)snap() else spring(dampingRatio=.537f,stiffness=420f),
                label="sakugaSortSlot",
            )
            val rotation by animateFloatAsState(if(active&&motion)tilt else 0f,
                animationSpec=if(!motion)snap() else spring(dampingRatio=.448f,stiffness=360f),
                label="sakugaSortTilt")
            Row(
                Modifier.offset{IntOffset(if(active)dx.roundToInt() else 0,y.roundToInt())}
                    .fillMaxWidth().height(48.dp)
                    .zIndex(if(active)10f else if(sibling!=0)3f else 2f)
                    .graphicsLayer{rotationZ=rotation;scaleX=if(active&&motion)1.025f else 1f;scaleY=if(active&&motion)1.025f else 1f}
                    .shadow(if(active)9.dp else 3.dp,shape,ambientColor=Color(0xFFB8B3FF),spotColor=Color(0xFFB8B3FF))
                    .background(card,shape).border(if(glass)1.dp else 1.6.dp,line,shape)
                    .semantics {
                        contentDescription=tab.label+", drag to reorder"
                        customActions=buildList {
                            if(index>0)add(CustomAccessibilityAction("Move earlier"){TabLayoutSetting.move(tab,-1);true})
                            if(index<items.lastIndex)add(CustomAccessibilityAction("Move later"){TabLayoutSetting.move(tab,1);true})
                        }
                    }.padding(horizontal=12.dp),
                verticalAlignment=Alignment.CenterVertically,
            ){
                // Dedicated grab handle avoids stealing normal settings-scroll gestures.
                Canvas(Modifier.size(32.dp,44.dp).pointerInput(tab,step){
                    detectDragGestures(
                        onDragStart={
                            dragging=tab;dy=0f;dx=0f;tilt=-4.5f
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                        },
                        onDrag={
                            change, delta ->
                            change.consume()
                            val i=currentItems.indexOf(tab)
                            if(i>=0){
                                dy=(dy+delta.y).coerceIn(-i*step-10.dp.toPx(),(currentItems.lastIndex-i)*step+10.dp.toPx())
                                dx=(dx+delta.x*.16f).coerceIn(-14.dp.toPx(),14.dp.toPx())
                                tilt=(-4.2f+delta.y*.28f).coerceIn(-9.5f,4.5f)
                            }
                        },
                        onDragEnd={
                            val i=currentItems.indexOf(tab)
                            if(i>=0){
                                val dest=(i+dy/step).roundToInt().coerceIn(currentItems.indices)
                                if(dest!=i){
                                    TabLayoutSetting.move(tab,dest-i)
                                    lockSlot=dest;lockCount++
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                                }
                            }
                            dragging=null;dx=0f;dy=0f;tilt=0f
                        },
                        onDragCancel={dragging=null;dx=0f;dy=0f;tilt=0f},
                    )
                }){
                    for(x in 0..1)for(y in 0..2)drawCircle(ink,1.8.dp.toPx(),
                        Offset(size.width*.5f+(x-.5f)*7.dp.toPx(),size.height*.5f+(y-1)*7.dp.toPx()))
                }
                Spacer(Modifier.width(6.dp))
                Icon(tab.icon,null,tint=ink,modifier=Modifier.size(21.dp))
                Spacer(Modifier.width(9.dp))
                Text(tab.label,color=ink,fontSize=14.sp,fontWeight=FontWeight.ExtraBold)
            }
        }}
        if(motion&&lockSlot>=0&&lockFx.value>.01f){
            Canvas(Modifier.matchParentSize().zIndex(12f)){
                val p=lockFx.value;val t=1f-p
                val y=lockSlot*step+24.dp.toPx()
                val lilac=Color(0xFFB8B3FF);val pink=Color(0xFFFF5FA8)
                for(side in listOf(-1f,1f)){
                    val x=if(side<0)5.dp.toPx() else size.width-5.dp.toPx()
                    val l=(15f+27f*t).dp.toPx()
                    val h=6.dp.toPx()*p
                    val jet=Path().apply{
                        moveTo(x,y-h);cubicTo(x+side*l*.4f,y-h*1.8f,x+side*l*.72f,y-h,x+side*l,y)
                        cubicTo(x+side*l*.6f,y+h,x+side*l*.3f,y+h*1.5f,x,y+h);close()
                    }
                    drawPath(jet,lilac.copy(alpha=p*.83f))
                    for(i in 0..1){
                        val yy=y+(if(i==0)-20f else 20f).dp.toPx()
                        val wedge=Path().apply{
                            moveTo(x,yy-3.dp.toPx());lineTo(x+side*10.dp.toPx()*p,yy)
                            lineTo(x,yy+3.dp.toPx());close()
                        }
                        drawPath(wedge,pink.copy(alpha=p))
                    }
                }
            }
            Text("LOCK!",color=Color(0xFFFF5FA8),fontWeight=FontWeight.Black,fontSize=13.sp,
                modifier=Modifier.align(Alignment.TopEnd).offset(y=(lockSlot*58+2).dp)
                    .graphicsLayer{alpha=lockFx.value}.zIndex(13f).padding(end=10.dp))
        }
    }
}
