package com.yuno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

/**
 * Android port of the connected liquid silhouette and release choreography in
 * finktheartist/sakuga-vfx/pull-refresh/pull-refresh.js (MIT).
 *
 * The original desktop demo connects two full-size cards. Yuno adapts those
 * proportions into a compact feed refresh slot: one capsule and round follower,
 * joined by the same narrowing cubic waist. A real layout spacer moves the feed,
 * rather than painting an unrelated click burst above it.
 */
internal class SakugaRefreshHost {
    val entries = mutableStateListOf<BarPullRefreshState>()
}
internal val LocalSakugaRefreshHost = staticCompositionLocalOf<SakugaRefreshHost?> { null }

@Composable
internal fun SakugaRefreshGap(modifier: Modifier = Modifier) {
    val state = LocalBarPullRefresh.current ?: return
    val host = LocalSakugaRefreshHost.current
    DisposableEffect(host, state) {
        host?.entries?.add(state)
        onDispose {
            host?.entries?.remove(state)
            state.chromeBounds = Rect.Zero
        }
    }
    val height = state.nativeGap()
    Box(
        modifier.fillMaxWidth().height(height)
            .onGloballyPositioned { c ->
                val p = c.positionInRoot()
                state.chromeBounds = Rect(p.x, p.y, p.x + c.size.width, p.y + c.size.height)
            },
    ) {
        // Preview and standalone surfaces cannot sample the app's backdrop.
        if (host == null && height > 0.dp) SakugaRefreshVisual(state, false, Modifier.fillMaxSize())
    }
}

/** Outside the recorded page layer, so a real backdrop never samples itself. */
@Composable
internal fun SakugaRefreshHostLayer(host: SakugaRefreshHost) {
    val state = host.entries.lastOrNull {
        it.nativeMotion && it.nativeGap() > 0.dp &&
            it.chromeBounds.width > 0f && it.chromeBounds.height > 0f
    } ?: return
    val b = state.chromeBounds
    val density = LocalDensity.current
    SakugaRefreshVisual(
        state,
        allowBackdrop = true,
        modifier = Modifier
            .offset { IntOffset(b.left.roundToInt(), b.top.roundToInt()) }
            .size(with(density) { b.width.toDp() }, with(density) { b.height.toDp() }),
    )
}

private data class RefreshGeometry(val top: Float, val bottom: Float, val lowerWidth: Float)

private fun geometry(w: Float, h: Float): RefreshGeometry {
    return RefreshGeometry(
        min(h * .43f, w * .15f),
        h - min(h * .43f, w * .20f),
        w * .245f,
    )
}

/** Single clockwise contour; the two subpaths exist only after a real release. */
private fun refreshContour(size: Size, pull: Float, detached: Boolean, recoil: Float): Path {
    val w = size.width
    val h = size.height
    val c = w / 2f
    val g = geometry(w,h)
    val r = min(w * .075f, g.top / 2f)
    val r2 = min(g.lowerWidth, (h - g.bottom) * .5f)
    val topW = (w * (.42f - .05f * pull)).coerceAtLeast(r)
    val botW = (g.lowerWidth - r2).coerceAtLeast(w * .07f)
    val mid = g.top + (g.bottom - g.top) * .51f
    val waistH = (g.bottom - g.top) * .25f
    // Source neck: lerp(46, 12.5, t^1.18), scaled for mobile width.
    val neck = w / 256f * (46f + (12.5f - 46f) * pull.pow(1.18f))
    val p = Path()
    if (h < w * .285f) {
        val rr = min(h / 2f, w * .10f)
        p.moveTo(rr,0f); p.lineTo(w-rr,0f)
        p.quadraticBezierTo(w,0f,w,rr)
        p.lineTo(w,h-rr); p.quadraticBezierTo(w,h,w-rr,h)
        p.lineTo(rr,h); p.quadraticBezierTo(0f,h,0f,h-rr)
        p.lineTo(0f,rr); p.quadraticBezierTo(0f,0f,rr,0f); p.close()
        return p
    }
    if (detached) {
        // Recoil the two facing edges, as in upstream rrect(... bulgeTop/bulgeBot).
        p.moveTo(r,0f); p.lineTo(w-r,0f)
        p.quadraticBezierTo(w,0f,w,r); p.lineTo(w,g.top-r)
        p.quadraticBezierTo(w,g.top,w-r,g.top)
        p.quadraticBezierTo(c,g.top+recoil*.7f,r,g.top)
        p.quadraticBezierTo(0f,g.top,0f,g.top-r); p.lineTo(0f,r)
        p.quadraticBezierTo(0f,0f,r,0f); p.close()
        val l=c-g.lowerWidth; val rr=c+g.lowerWidth; val y=g.bottom
        p.moveTo(l+r2,y); p.quadraticBezierTo(c,y-recoil,rr-r2,y)
        p.quadraticBezierTo(rr,y,rr,y+r2); p.lineTo(rr,h-r2)
        p.quadraticBezierTo(rr,h,rr-r2,h); p.lineTo(l+r2,h)
        p.quadraticBezierTo(l,h,l,h-r2); p.lineTo(l,y+r2)
        p.quadraticBezierTo(l,y,l+r2,y); p.close()
        return p
    }
    p.moveTo(r,0f); p.lineTo(w-r,0f)
    p.quadraticBezierTo(w,0f,w,r); p.lineTo(w,g.top-r)
    p.quadraticBezierTo(w,g.top,w-r,g.top)
    p.lineTo(c+topW,g.top)
    p.cubicTo(c+topW*.44f,g.top,c+neck,mid-waistH,c+neck,mid)
    p.cubicTo(c+neck,mid+waistH,c+botW*.44f,g.bottom,c+botW,g.bottom)
    val l=c-g.lowerWidth; val rr=c+g.lowerWidth
    p.lineTo(rr-r2,g.bottom); p.quadraticBezierTo(rr,g.bottom,rr,g.bottom+r2)
    p.lineTo(rr,h-r2); p.quadraticBezierTo(rr,h,rr-r2,h)
    p.lineTo(l+r2,h); p.quadraticBezierTo(l,h,l,h-r2)
    p.lineTo(l,g.bottom+r2); p.quadraticBezierTo(l,g.bottom,l+r2,g.bottom)
    p.lineTo(c-botW,g.bottom)
    p.cubicTo(c-botW*.44f,g.bottom,c-neck,mid+waistH,c-neck,mid)
    p.cubicTo(c-neck,mid-waistH,c-topW*.44f,g.top,c-topW,g.top)
    p.lineTo(r,g.top); p.quadraticBezierTo(0f,g.top,0f,g.top-r)
    p.lineTo(0f,r); p.quadraticBezierTo(0f,0f,r,0f); p.close()
    return p
}

private data class RefreshMask(val pull: Float, val detached: Boolean, val recoil: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(refreshContour(size,pull,detached,recoil))
}

@Composable
private fun SakugaRefreshVisual(state: BarPullRefreshState, allowBackdrop: Boolean, modifier: Modifier) {
    val glass = SakugaAppearance.style == SakugaAppearance.Style.Glass
    val dark = isDarkTheme()
    val density = LocalDensity.current
    val pull = (state.offsetPx / state.thresholdPx.coerceAtLeast(1f) * 56f / 84f).coerceIn(0f,1f)
    val pulse = state.snapPulse.coerceIn(0f,1f)
    val elapsed = (1f-pulse)*.52f
    val detached = state.snapped || state.refreshing
    val recoil = if (pulse > 0f) with(density) { 13.dp.toPx() } * exp(-5.5f*elapsed) * cos(20.25f*elapsed) else 0f
    val shape = remember(pull,detached,recoil) { RefreshMask(pull,detached,recoil) }
    val realGlass = glass && allowBackdrop && LocalLiquidGlassEnabled.current && isGlassSupported()
    val ink = if (glass && dark) Color(0xFFF5F0FF) else Color(0xFF1D1A4A)
    val rim = if (glass) Color(0xFFB8C5FB) else Color(0xFF1D1A4A)
    val label = when {
        pulse > .12f -> "SPLASH!"
        state.refreshing -> "Refreshing"
        state.atSizeLimit() -> "Release to refresh"
        else -> "Pull to refresh"
    }
    val height = state.nativeGap()
    if (height <= 0.dp) return
    Box(modifier) {
        Box(Modifier.align(Alignment.TopCenter).width(204.dp).fillMaxHeight()) {
            // Lens accepts only CornerBasedShape. Apply the supported rounded
            // optical lens then clip its output to the dynamic liquid silhouette.
            // The waist itself is a native vector, not a custom SDF shader.
            if (realGlass) Box(
                Modifier.matchParentSize().clip(shape).liquidGlass(
                    RoundedCornerShape(16.dp),
                    surfaceTint = if (dark) Color(0x5A344264) else Color(0x66F1F3FF),
                )
            )
            Canvas(Modifier.matchParentSize()) {
                val path = refreshContour(size,pull,detached,recoil)
                if (!glass) {
                    translate(4.dp.toPx(),5.dp.toPx()) { drawPath(path,Color(0xFFB8B3FF)) }
                    drawPath(path,Color.White)
                } else {
                    drawPath(path, Brush.verticalGradient(listOf(
                        Color(0x66DFE4FF), Color(0x333B5D9A), Color(0x66AEBAFF)
                    )))
                }
                drawPath(path,rim.copy(alpha=if(glass) .74f else 1f), style=Stroke(if(glass) 1.dp.toPx() else 1.8.dp.toPx()))
                // Actual circular follower/arrow; the waist stretches with the finger.
                if (size.height >= size.width*.285f) {
                    val g=geometry(size.width,size.height)
                    val c=Offset(size.width*.5f,(g.bottom+size.height)*.5f)
                    val rr=min(10.dp.toPx(),(size.height-g.bottom)*.31f)
                    drawArc(ink,35f,290f,false,c-Offset(rr,rr),Size(rr*2,rr*2),style=Stroke(1.8.dp.toPx()))
                    val arrow=Path().apply {
                        moveTo(c.x+rr*.8f,c.y-rr*.75f)
                        lineTo(c.x+rr*.95f,c.y-rr*.12f)
                        lineTo(c.x+rr*.30f,c.y-rr*.24f); close()
                    }
                    drawPath(arrow,ink)
                }
            }
            if (height >= 24.dp) Text(
                label,
                color = ink,
                fontWeight = if (pulse > .12f) FontWeight.Black else FontWeight.Bold,
                fontSize = if (pulse > .12f) 14.sp else 12.sp,
                maxLines = 1,
                modifier = if (height >= 58.dp) Modifier.align(Alignment.TopCenter).padding(top=5.dp)
                           else Modifier.align(Alignment.Center),
            )
        }
        if (pulse > .005f) Canvas(Modifier.matchParentSize()) {
            drawSakugaLiquidBurst(elapsed, Offset(size.width*.5f, min(size.height*.47f,24.dp.toPx())),
                halfWidth = min(102.dp.toPx(),size.width*.40f),
                scale = .57.dp.toPx() * if (SakugaAppearance.motion == SakugaAppearance.MotionLevel.Cinematic) 1.12f else 1f,
                glass = glass)
        }
    }
}

private data class Plume(val side: Float,val ox: Float,val oy: Float,val angle: Float,val bend: Float,
                         val len: Float,val thick: Float,val delay: Float,val duration: Float,val stroke: Float)
private val plumeSpecs = listOf(
    Plume(-1f,-6f,2f,3.42159f,-.34f,74f,11.5f,0f,.48f,1.35f),
    Plume(-1f,-7f,15f,2.90159f,-.26f,50f,7.8f,.02f,.44f,1.25f),
    Plume(-1f,-10f,-12f,3.66159f,-.22f,56f,3.8f,.01f,.38f,1.05f),
    Plume(1f,6f,0f,-.24f,.36f,78f,12f,.01f,.49f,1.35f),
    Plume(1f,7f,14f,.26f,.24f,48f,7.6f,.03f,.43f,1.25f),
    Plume(1f,10f,-13f,-.48f,.20f,58f,3.9f,.02f,.39f,1.05f),
    Plume(-1f,6f,-59f,-2.28f,-.35f,54f,5.8f,.02f,.42f,1.2f),
    Plume(1f,-6f,-59f,-.84f,.37f,56f,6f,.02f,.43f,1.2f),
)
private fun unit(x:Float)=x.coerceIn(0f,1f)
private fun out(x:Float)=1f-(1f-unit(x)).pow(3)
private fun inn(x:Float)=unit(x).pow(3)
private fun back(x:Float):Float {
    val q=unit(x)-1f
    return 1f+2.70158f*q*q*q+1.70158f*q*q
}

/** Eight original tapered plume timings and parabolic arcs, scaled for the
 * native feed. The ten droplets use deterministic source velocity/radius
 * families so recorded motion is reproducible. */
private fun DrawScope.drawSakugaLiquidBurst(t:Float, center:Offset, halfWidth:Float, scale:Float, glass:Boolean) {
    val fill=if(glass)Color(0xD9E2E9FF) else Color.White
    val shade=Color(0xFFB8B3FF)
    val line=if(glass)Color(0xFFBFCFFF) else Color(0xFF1D1A4A)
    for (pl in plumeSpecs) {
        if(t<pl.delay||t>=pl.delay+pl.duration)continue
        val k=unit((t-pl.delay)/pl.duration)
        val u1=.22f+.88f*out(k/.56f)
        val u0=.02f+.94f*inn((k-.10f)/.90f)
        val decay=back(k/.20f)*(1f-inn((k-.38f)/.62f))
        if(u1-u0<.04f||pl.thick*decay<.7f)continue
        val ca=cos(pl.angle); val sa=sin(pl.angle)
        val ox=center.x+pl.side*halfWidth+pl.ox*scale
        val oy=center.y+pl.oy*scale
        val n=20
        val outer=Array(n+1){Offset.Zero}; val inner=Array(n+1){Offset.Zero}
        for(i in 0..n){
            val s=i.toFloat()/n; val u=u0+(u1-u0)*s
            val lx=pl.len*scale*u; val ly=pl.bend*pl.len*scale*u*u
            val ty=2f*pl.bend*u; val norm=sqrt(1f+ty*ty)
            val px=-ty/norm; val py=1f/norm
            val wx=ox+ca*lx-sa*ly; val wy=oy+sa*lx+ca*ly
            val nx=ca*px-sa*py; val ny=sa*px+ca*py
            val env=s.pow(1.05f)*(1f-s).pow(.78f)*3.25f*decay
            val wo=pl.thick*scale*env*1.15f*(1f+.08f*sin(s*PI.toFloat()*3f-.5f))
            val wi=pl.thick*scale*env*.62f*(1f-.24f*sin(s*PI.toFloat()))
            val sign=if(pl.bend>=0f)-1f else 1f
            outer[i]=Offset(wx+nx*wo*sign,wy+ny*wo*sign)
            inner[i]=Offset(wx-nx*wi*sign,wy-ny*wi*sign)
        }
        val path=Path().apply {
            moveTo(outer[0].x,outer[0].y)
            for(i in 1 until n){ val m=(outer[i]+outer[i+1])*.5f; quadraticBezierTo(outer[i].x,outer[i].y,m.x,m.y) }
            lineTo(outer[n].x,outer[n].y)
            for(i in n-1 downTo 1){ val m=(inner[i]+inner[i-1])*.5f; quadraticBezierTo(inner[i].x,inner[i].y,m.x,m.y) }
            close()
        }
        translate(1.5f*scale,2f*scale){drawPath(path,shade)}
        drawPath(path,fill); drawPath(path,line,style=Stroke(pl.stroke*scale))
    }
    val angles=floatArrayOf(-2.48f,-2.18f,2.66f,2.38f,-2.30f,-.66f,-.96f,.48f,.76f,-.84f)
    val y0=floatArrayOf(-28f,-42f,28f,48f,-62f,-28f,-42f,28f,48f,-62f)
    val velocities=floatArrayOf(215f,200f,205f,160f,215f,218f,200f,205f,160f,215f)
    val radii=floatArrayOf(4.5f,3.8f,4.8f,3.6f,3.8f,4.6f,3.8f,4.8f,3.6f,3.8f)
    for(i in angles.indices){
        val a=angles[i]; val v=velocities[i]*scale
        val vx=cos(a)*v; val vy=sin(a)*v+760f*scale*t
        val x=center.x+(if(i<5)-1f else 1f)*(halfWidth+10f*scale)+vx*t
        val y=center.y+y0[i]*scale+sin(a)*v*t+380f*scale*t*t
        val r=radii[i]*scale*back(t/.08f)*(1f-inn((t/.52f-.56f)/.44f))
        if(r<.6f)continue
        val angle=atan2(vy,vx); val ca=cos(angle); val sa=sin(angle)
        fun point(px:Float,py:Float)=Offset(x+ca*px-sa*py,y+sa*px+ca*py)
        val tail=1.5f+1.3f*unit(hypot(vx,vy)/(240f*scale))
        val tip=point(-r*tail,0f)
        val a1=point(-r*.55f,-r*1.02f);val a2=point(r*.45f,-r*.88f)
        val b1=point(r*1.65f,0f);val b2=point(r*.45f,r*.88f)
        val c1=point(-r*.55f,r*1.02f)
        val drop=Path().apply{
            moveTo(tip.x,tip.y);quadraticBezierTo(a1.x,a1.y,a2.x,a2.y)
            quadraticBezierTo(b1.x,b1.y,b2.x,b2.y);quadraticBezierTo(c1.x,c1.y,tip.x,tip.y);close()
        }
        translate(scale,scale){drawPath(drop,shade)}
        drawPath(drop,fill);drawPath(drop,line,style=Stroke(1.3f*scale))
    }
}
