package br.com.frenchdiag.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import kotlin.math.*

internal data class CameraEdge(val a:Offset,val b:Offset)
internal data class CameraCutout(val bounds:Rect,val edges:List<CameraEdge> = emptyList())
internal data class CameraTrack(val points:List<Offset>,val height:Float)
internal val LocalShiftCameraCutouts=staticCompositionLocalOf<List<CameraCutout>?>{null}

/** Read the root window's current cutout. No camera access or insets listener replacement. */
@Composable internal fun cameraCutouts():List<CameraCutout> {
    val provided=LocalShiftCameraCutouts.current
    if(provided!=null)return provided
    val view=LocalView.current
    val configuration=LocalConfiguration.current
    val density=LocalDensity.current
    // Reading Compose insets invalidates this snapshot on rotation and system-bar changes.
    val top=WindowInsets.displayCutout.getTop(density)
    val left=WindowInsets.displayCutout.getLeft(density,androidx.compose.ui.unit.LayoutDirection.Ltr)
    val cutout=ViewCompat.getRootWindowInsets(view)?.displayCutout
    return remember(cutout,configuration.orientation,configuration.screenWidthDp,configuration.screenHeightDp,top,left) {
        val values=if(Build.VERSION.SDK_INT>=31)cutout?.cutoutPath?.approximate(.5f) else null
        val edges=if(values==null)emptyList()else (3 until values.size step 3).mapNotNull{i->
            if(values[i]==values[i-3])null else CameraEdge(Offset(values[i-2],values[i-1]),Offset(values[i+1],values[i+2]))
        }
        cutout?.boundingRects.orEmpty().filter{it.width()>0 && it.height()>0}.map{r->
            val bounds=Rect(r.left.toFloat(),r.top.toFloat(),r.right.toFloat(),r.bottom.toFloat())
            CameraCutout(bounds,edges.filter{max(it.a.x,it.b.x)>=bounds.left && min(it.a.x,it.b.x)<=bounds.right && max(it.a.y,it.b.y)>=bounds.top && min(it.a.y,it.b.y)<=bounds.bottom})
        }
    }
}

/** Coordinates are window pixels, not dp or a hard-coded screen/camera model. */
internal fun cameraTrack(enabled:Boolean,landscape:Boolean,origin:Offset,width:Float,stroke:Float,
                         cutouts:List<CameraCutout>,density:Float):CameraTrack? {
    if(!enabled || landscape || width<=0 || (!origin.x.isFinite() || !origin.y.isFinite()) || !width.isFinite() || density<=0)return null
    val clearance=stroke/2+4*density
    val baseline=stroke/2
    val relevant=cutouts.filter { c->
        c.bounds.bottom>origin.y+baseline-stroke/2 && c.bounds.top<=origin.y+32*density &&
            c.bounds.right+clearance>origin.x && c.bounds.left-clearance<origin.x+width
    }
    if(relevant.isEmpty())return null
    // Enclose the actual camera outline in a circle. Vendors often return a rectangular
    // exclusion area; using its flat bottom produced the old squared U shape.
    data class Profile(val cx:Float,val cy:Float,val radius:Float,val join:Float,val shoulder:Float) {
        val rise get()=sqrt((radius*radius-join*join).coerceAtLeast(0f))
        val joinY get()=cy+rise
        val slope get()=join/rise.coerceAtLeast(.01f)
        fun y(x:Float):Float {
            val distance=abs(x-cx)
            if(distance<=join)return cy+sqrt((radius*radius-distance*distance).coerceAtLeast(0f))
            if(distance>=join+shoulder)return origin.y+baseline
            // Monotone cubic shoulder: horizontal at the straight track, tangent to the
            // circular arc at its other end. Control points cannot overshoot the baseline.
            val start=cx-join-shoulder
            val end=cx-join
            val sample=cx-distance
            val base=origin.y+baseline
            val delta=(joinY-base).coerceAtLeast(0f)
            val handle=min(shoulder/3,delta/slope.coerceAtLeast(.01f)*.7f)
            fun cubic(t:Float,a:Float,b:Float,c:Float,d:Float):Float {
                val u=1-t;return u*u*u*a+3*u*u*t*b+3*u*t*t*c+t*t*t*d
            }
            var lo=0f;var hi=1f
            repeat(18){val t=(lo+hi)/2;if(cubic(t,start,start+shoulder*.45f,end-handle,end)<sample)lo=t else hi=t}
            return cubic((lo+hi)/2,base,base,joinY-slope*handle,joinY)
        }
    }
    val profiles=relevant.map{c->
        val vertices=c.edges.flatMap{listOf(it.a,it.b)}
        val envelope=if(vertices.isNotEmpty())Rect(vertices.minOf{it.x},vertices.minOf{it.y},vertices.maxOf{it.x},vertices.maxOf{it.y})else c.bounds
        val hw=envelope.width/2;val hh=envelope.height/2
        val bodyRadius=if(vertices.isEmpty())hypot(hw,hh)else vertices.maxOf{hypot(it.x-envelope.center.x,it.y-envelope.center.y)}
        val radius=bodyRadius+clearance
        var join=min(hw+clearance,radius*.9f)
        val minimumRise=(origin.y+baseline+1*density-envelope.center.y).coerceAtLeast(0f)
        if(minimumRise<radius)join=min(join,sqrt((radius*radius-minimumRise*minimumRise).coerceAtLeast(0f)))
        Profile(envelope.center.x,envelope.center.y,radius,join,max(18*density,join*.65f))
    }
    val count=ceil(width/max(.5f,density*.5f)).toInt().coerceIn(2,4096)
    val points=(0..count).map { i->
        val x=width*i/count
        Offset(x,max(baseline,profiles.maxOf{it.y(origin.x+x)}-origin.y))
    }
    return CameraTrack(points,points.maxOf{it.y}+stroke/2)
}

@Composable internal fun CameraShiftSegments(track:CameraTrack,stroke:Float,gap:Float,active:Int,lit:Boolean,color:Color,unlit:Color) {
    val density=LocalDensity.current
    val segments=remember(track,gap,stroke) {
        val path=android.graphics.Path().apply{moveTo(track.points.first().x,track.points.first().y);track.points.drop(1).forEach{lineTo(it.x,it.y)}}
        val measure=android.graphics.PathMeasure(path,false)
        val each=measure.length/8
        val actualStroke=min(stroke,each*.7f)
        val trim=(actualStroke+min(gap,each*.15f))/2
        (0 until 8).map { i->
            android.graphics.Path().also { segment->measure.getSegment(i*each+trim,(i+1)*each-trim,segment,true) }
        } to actualStroke
    }
    Canvas(Modifier.fillMaxWidth().height(with(density){track.height.toDp()}).testTag("shift_camera_contour")) {
        segments.first.forEachIndexed{i,segment->
            val composePath=segment.asComposePath()
            drawPath(composePath,if(i<active || lit)color else unlit,style=Stroke(segments.second,cap=StrokeCap.Round))
        }
    }
}
