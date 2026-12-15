package com.yuno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Drop only among visible upcoming queue rows; cancelled gestures never reorder. */
@Composable
internal fun SakugaQueueHandle(index:Int, ids:List<String>, listState:LazyListState, enabled:Boolean, onMove:(Int,Int,List<String>)->Unit) {
    val effect=gestureMotion(SakugaDesign.Effect.Sortable)
    val color=MaterialTheme.colorScheme.onSurfaceVariant
    val move by rememberUpdatedState(onMove)
    var target by remember(index,ids) { mutableStateOf(index) }
    var dragging by remember(index,ids) { mutableStateOf(false) }
    val semantics=Modifier.semantics {
        contentDescription="Reorder queue item"
        customActions=if(!enabled) emptyList() else buildList {
            if(index>0) add(CustomAccessibilityAction("Move up") { move(index,index-1,ids); true })
            if(index<ids.lastIndex) add(CustomAccessibilityAction("Move down") { move(index,index+1,ids); true })
        }
    }
    Canvas(Modifier.size(44.dp).then(semantics).pointerInput(index,ids,enabled) {
        if(!enabled) return@pointerInput
        var y=0f
        detectDragGestures(
            onDragStart={
                val row=listState.layoutInfo.visibleItemsInfo.firstOrNull{it.index==index}
                dragging=row!=null
                target=index
                y=row?.let{it.offset+it.size/2f}?:0f
            },
            onDragCancel={ dragging=false;target=index },
            onDragEnd={
                if(dragging&&target!=index) move(index,target,ids)
                dragging=false
                target=index
            }
        ){ change,delta ->
            if(dragging){
                change.consume()
                y+=delta.y
                target=listState.layoutInfo.visibleItemsInfo.filter{it.index in ids.indices}
                    .minByOrNull{abs(it.offset+it.size/2f-y)}?.index?:index
            }
        }
    }) {
        val active=dragging&&effect
        val ink=if(active) SakugaPink else color
        val w=7.dp.toPx()
        for(i in -1..1) drawLine(ink,Offset(center.x-w,center.y+i*4.dp.toPx()),Offset(center.x+w,center.y+i*4.dp.toPx()),2.dp.toPx(),cap=StrokeCap.Round)
        if(active) {
            val r=13.dp.toPx()
            for(side in listOf(-1f,1f)) {
                val x=center.x+side*r
                drawLine(SakugaPink,Offset(x,center.y-r),Offset(x,center.y+r),2.dp.toPx())
                drawLine(SakugaPink,Offset(x,center.y-r),Offset(x-side*4.dp.toPx(),center.y-r),2.dp.toPx())
                drawLine(SakugaPink,Offset(x,center.y+r),Offset(x-side*4.dp.toPx(),center.y+r),2.dp.toPx())
            }
        }
    }
}
