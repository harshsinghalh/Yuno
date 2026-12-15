package com.yuno

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.*

/**
 * Native seam cut (135ms), staggered menu is handled by OverlayDrop, closing
 * ring (440ms) and dispersing smoke (650ms) from Sakuga select/select.js.
 * Shape is adapted to the actual control anchor, including upward-opening
 * cinema menus. English replaces the source lettering.
 */
@Composable
internal fun SakugaSelectSeamFx(anchor: Rect, above: Boolean, open: Boolean, modifier: Modifier) {
    val phase = remember { Animatable(0f) }
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
            strokeJoin = Paint.Join.ROUND
        }
    }
    LaunchedEffect(open) {
        phase.snapTo(0f)
        phase.animateTo(1f, tween(if(open) 135 else 650, easing=LinearEasing))
    }
    Canvas(modifier) {
        val t=phase.value
        if(t>=.999f)return@Canvas
        val dir=if(above)-1f else 1f
        val y=if(above)anchor.top else anchor.bottom
        val cx=anchor.center.x
        val w=max(anchor.width,56.dp.toPx())
        val pink=Color(0xFFFF5FA8);val lavender=Color(0xFFB8B3FF)
        val opacity=(1f-t).coerceIn(0f,1f)
        if(open) {
            val q=1f-(1f-t).pow(3)
            val a=cx-w*(.62f+q*.35f)
            val b=cx+w*(.62f+q*.35f)
            val h=(8.dp.toPx()+12.dp.toPx()*q)*opacity
            val blade=Path().apply{
                moveTo(a,y);quadraticBezierTo(cx,y+dir*h*1.5f,b,y)
                quadraticBezierTo(cx,y+dir*h*.25f,a,y);close()
            }
            drawPath(blade,lavender.copy(alpha=opacity))
            val inner=Path().apply{
                moveTo(a+w*.12f,y);quadraticBezierTo(cx,y+dir*h,b-w*.12f,y)
                quadraticBezierTo(cx,y+dir*h*.12f,a+w*.12f,y);close()
            }
            drawPath(inner,pink.copy(alpha=opacity))
            drawLine(Color.White.copy(alpha=opacity),Offset(a,y),Offset(b,y),strokeWidth=1.5.dp.toPx())
            for(i in 0..7){
                val side=if(i<4)-1f else 1f
                val x=cx+side*(w*.42f+(8+i%4*5).dp.toPx()*q)
                val yy=y+dir*((i%4-1.5f)*6.dp.toPx()+q*14.dp.toPx())
                val r=3.dp.toPx()*opacity
                val shard=Path().apply{moveTo(x,yy-r);lineTo(x+side*r*2,yy);lineTo(x,yy+r);close()}
                drawPath(shard,pink.copy(alpha=opacity))
            }
        } else {
            val ringT=(t*.65f/.44f).coerceIn(0f,1f)
            if(ringT<1f) {
                val rx=w*(.42f+ringT*.43f)
                val ry=(8f+14f*ringT).dp.toPx()
                drawOval(lavender.copy(alpha=(1f-ringT)*.85f),
                    Offset(cx-rx,y-ry),Size(rx*2,ry*2),style=Stroke((3.5f*(1f-ringT)+.4f).dp.toPx()))
            }
            for(i in 0..7){
                val a=i*PI.toFloat()/4f
                val rx=w*.48f+30.dp.toPx()*t
                val center=Offset(cx+cos(a)*rx,y+sin(a)*18.dp.toPx()-dir*t*14.dp.toPx())
                val radius=(5f+8f*t).dp.toPx()*opacity
                if(radius>0.5f){
                    drawCircle(lavender.copy(alpha=opacity*.75f),radius,center)
                    drawCircle(Color.White.copy(alpha=opacity*.72f),radius*.70f,center-Offset(radius*.23f,radius*.24f))
                }
            }
        }
        val word=if(open)"SLASH!" else "SNAP!"
        val textAlpha=(if(open) opacity else (1f-t).coerceIn(0f,1f))*.9f
        val tx=cx.coerceIn(min(40.dp.toPx(),size.width/2),max(size.width-40.dp.toPx(),size.width/2))
        val ty=(y-dir*10.dp.toPx()).coerceIn(min(18.dp.toPx(),size.height/2),max(size.height-4.dp.toPx(),size.height/2))
        drawIntoCanvas { c ->
            paint.textSize=15.dp.toPx()
            paint.color=Color(0xFF1D1A4A).toArgb();paint.alpha=(255*textAlpha).toInt()
            paint.style=Paint.Style.STROKE;paint.strokeWidth=2.dp.toPx()
            c.nativeCanvas.drawText(word,tx,ty,paint)
            paint.color=Color.White.toArgb();paint.alpha=(255*textAlpha).toInt();paint.style=Paint.Style.FILL
            c.nativeCanvas.drawText(word,tx,ty,paint)
        }
    }
}
