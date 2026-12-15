package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.*

/** Source tabs/tabs.js: real selected-tab spring travel -> landing ticks,
 * directional puff and speed lines; second smaller puff 90ms later.
 * Shared by the original and actual refractive glass navigation bars.
 */
@Composable
internal fun SakugaTabLandingFx(
    selected: Int,
    target: Offset,
    cellWidthPx: Float,
    cellHeightPx: Float,
    center: () -> Offset,
    modifier: Modifier,
) {
    val active=SakugaAppearance.effectsEnabled && !rememberReducedMotion()
    val dark = isDarkTheme()
    val currentCenter by rememberUpdatedState(center)
    val currentTarget by rememberUpdatedState(target)
    var previous by remember { mutableIntStateOf(selected) }
    var direction by remember { mutableIntStateOf(1) }
    val landing=remember { Animatable(1f) }
    LaunchedEffect(selected,active) {
        val old=previous
        previous=selected
        if(!active||selected<0||old<0||old==selected){landing.snapTo(1f);return@LaunchedEffect}
        direction=if(selected>old)1 else -1
        landing.snapTo(1f)
        // The source does not emit the puff when clicked: it waits until the
        // moving indicator is within 3px of the destination.
        withTimeoutOrNull(650) { snapshotFlow { abs(currentCenter().x-currentTarget.x) }.first{it<3f} }
        landing.snapTo(0f)
        landing.animateTo(1f,tween(700,easing=LinearEasing))
    }
    if(!active||cellWidthPx<=0||selected<0)return
    Canvas(modifier) {
        val c=currentCenter()
        val lag=currentTarget.x-c.x
        val dir=if(abs(lag)>3f)sign(lag) else direction.toFloat()
        val moving=(abs(lag)/cellWidthPx).coerceIn(0f,1f)
        val lavender=Color(0xFFB8B3FF)
        val pink=Color(0xFFFF5FA8)
        val ink=if(dark)Color(0xFFEEEAFF) else Color(0xFF1D1A4A)
        if(moving>.035f){
            for(i in 0..3){
                val x=c.x-dir*(cellWidthPx*.40f+(i*5f).dp.toPx())
                val y=c.y+((i-1.5f)*5f).dp.toPx()
                drawLine(lavender.copy(alpha=moving*(.75f-i*.11f)),
                    Offset(x,y),Offset(x-dir*(12f+22f*moving).dp.toPx(),y),1.5.dp.toPx(),StrokeCap.Round)
            }
        }
        val t=landing.value*.7f
        if(t>=.699f)return@Canvas
        val a=(1f-t/.7f).coerceIn(0f,1f)
        // Three pointed wedges above the landing edge (life .5s).
        if(t<.5f)for(i in 0..2){
            val ang=(-PI/2+(i-1)*.32).toFloat()
            val origin=Offset(currentTarget.x,currentTarget.y-cellHeightPx*.48f-4.dp.toPx())
            val length=(5f+15f*(1f-t/.5f)).dp.toPx()
            val tip=origin+Offset(cos(ang)*length,sin(ang)*length)
            val base=origin+Offset(cos(ang)*3.dp.toPx(),sin(ang)*3.dp.toPx())
            val n=Offset(-sin(ang)*2.4.dp.toPx(),cos(ang)*2.4.dp.toPx())
            val p=Path().apply{moveTo((base+n).x,(base+n).y);lineTo(tip.x,tip.y);lineTo((base-n).x,(base-n).y);close()}
            drawPath(p,pink.copy(alpha=(1f-t/.5f).coerceIn(0f,1f)))
        }
        // Upstream: main puff 4 lobes, then a delayed 3-lobe smaller puff.
        for(group in 0..1){
            val tt=t-group*.09f
            val life=if(group==0).7f else .55f
            if(tt<0f||tt>=life)continue
            val fade=(1f-tt/life)
            val cx=currentTarget.x-dir*(cellWidthPx/2+(12f+group*8f+tt*20f).dp.toPx())
            val cy=currentTarget.y+(-6f+group*20f-tt*12f).dp.toPx()
            for(i in 0 until (if(group==0)4 else 3)){
                val r=(4f+2f*i+tt*5f).dp.toPx()*fade
                val pos=Offset(cx-dir*(i*4f).dp.toPx(),cy+(i%2*3f).dp.toPx())
                drawCircle(lavender.copy(alpha=fade*.80f),r,pos)
                drawCircle(ink.copy(alpha=fade*.14f),r*.78f,pos+Offset(1.dp.toPx(),2.dp.toPx()))
                drawCircle(Color.White.copy(alpha=fade*.65f),r*.68f,pos-Offset(1.dp.toPx(),1.dp.toPx()))
            }
        }
        if(t<.24f)for(i in 0..3){
            val x=currentTarget.x-dir*(cellWidthPx*.50f+2.dp.toPx())
            val y=currentTarget.y+((i-1.5f)*4f).dp.toPx()
            drawLine(ink.copy(alpha=(1f-t/.24f)*.65f),Offset(x,y),
                Offset(x-dir*34.dp.toPx(),y),1.dp.toPx(),StrokeCap.Round)
        }
    }
}

