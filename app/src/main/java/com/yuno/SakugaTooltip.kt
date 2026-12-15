package com.yuno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay

/** Long-press help for controls that have no existing long-press action.
 * Popup contains real accessible text; effect off never removes the help.
 */
@Composable
internal fun SakugaHintAnchor(label:String,modifier:Modifier=Modifier,content:@Composable (() -> Unit)->Unit) {
    var shown by remember(label){mutableStateOf(false)}
    Box(modifier) {
        content { shown=true }
        if(shown) {
            LaunchedEffect(label) { delay(2200); shown=false }
            val offset=with(LocalDensity.current){ 6.dp.roundToPx() }
            Popup(alignment=Alignment.BottomCenter,offset=IntOffset(0,offset),
                onDismissRequest={shown=false},properties=PopupProperties(focusable=true)) {
                val c=MaterialTheme.colorScheme
                val animate=gestureMotion(SakugaDesign.Effect.Tooltip)
                val t=remember { Animatable(if(animate) .35f else 1f) }
                LaunchedEffect(animate) {
                    if(animate){ t.snapTo(.35f); t.animateTo(1f,spring(dampingRatio=.62f,stiffness=580f)) }
                    else t.snapTo(1f)
                }
                Box(Modifier.graphicsLayer {
                    scaleX=t.value;scaleY=(.7f+.3f*t.value)
                }.drawWithContent {
                    drawContent()
                    val life=(1f-t.value).coerceIn(0f,1f)
                    if(animate&&life>0f) for(i in 0..3) {
                        val x=size.width*(i+1)/5f
                        drawLine(SakugaLilac,Offset(x,0f),Offset(x,-12.dp.toPx()*life),2.dp.toPx()*life,cap=StrokeCap.Round)
                    }
                }.sakugaInkSurface(RoundedCornerShape(12.dp))
                    .semantics { liveRegion=LiveRegionMode.Polite }
                    .padding(horizontal=12.dp,vertical=8.dp)) {
                    Text(label,color=c.onSurface,fontWeight=FontWeight.Bold,fontSize=13.sp)
                }
            }
        }
    }
}
