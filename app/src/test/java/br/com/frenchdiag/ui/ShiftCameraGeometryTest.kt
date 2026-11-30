package br.com.frenchdiag.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.*
import org.junit.Test

class ShiftCameraGeometryTest {
    private val camera=CameraCutout(Rect(170f,0f,222f,32f))
    @Test fun optionOffLandscapeAndMissingOrClearedCameraNeverBendTheBar() {
        assertNull(cameraTrack(false,false,Offset.Zero,393f,8f,listOf(camera),1f))
        assertNull(cameraTrack(true,true,Offset.Zero,393f,8f,listOf(camera),1f))
        assertNull(cameraTrack(true,false,Offset.Zero,393f,8f,emptyList(),1f))
        assertNull(cameraTrack(true,false,Offset(0f,40f),393f,8f,listOf(camera),1f))
        assertNull(cameraTrack(true,false,Offset(250f,0f),100f,8f,listOf(camera),1f))
        assertNull(cameraTrack(true,false,Offset.Unspecified,393f,8f,listOf(camera),1f))
    }
    @Test fun boundsFallbackStaysOutsideTheEntireCameraAndRetainsStraightEnds() {
        val plan=cameraTrack(true,false,Offset.Zero,393f,8f,listOf(camera),1f)!!
        val under=plan.points.filter{it.x in 170f..222f}
        assertTrue(under.isNotEmpty());assertTrue(under.all{it.y-4f>=36f})
        assertEquals(4f,plan.points.first().y,.01f);assertEquals(4f,plan.points.last().y,.01f)
        assertTrue(plan.height>=44f)
        assertTrue(plan.points.zipWithNext().all{(a,b)->a.x<b.x && kotlin.math.abs(a.y-b.y)<8f})
    }
    @Test fun circularArcHasNoFlatBottomAndJoinsTheStraightTrackSmoothly() {
        val plan=cameraTrack(true,false,Offset.Zero,393f,8f,listOf(camera),1f)!!
        val cx=camera.bounds.center.x
        val top=plan.points.maxOf{it.y}
        val flat=plan.points.filter{kotlin.math.abs(it.y-top)<.02f}
        assertTrue(flat.last().x-flat.first().x<4f)
        val r=kotlin.math.hypot(camera.bounds.width/2,camera.bounds.height/2)+8f
        plan.points.filter{kotlin.math.abs(it.x-cx)<20f}.forEach{point->
            val d=kotlin.math.hypot(point.x-cx,point.y-camera.bounds.center.y)
            assertEquals(r,d,.02f)
        }
        val slopes=plan.points.zipWithNext().map{(a,b)->(b.y-a.y)/(b.x-a.x)}
        assertTrue(slopes.zipWithNext().all{(a,b)->kotlin.math.abs(a-b)<.5f})
    }
    @Test fun nativeLowerContourAndWindowOffsetsAreUsedInsteadOfAssumingCenteredCamera() {
        val edges=listOf(CameraEdge(Offset(20f,10f),Offset(30f,25f)),CameraEdge(Offset(30f,25f),Offset(40f,10f)))
        val native=CameraCutout(Rect(20f,0f,40f,40f),edges)
        val plan=cameraTrack(true,false,Offset(10f,5f),180f,4f,listOf(native),1f)!!
        val middle=plan.points.minBy{kotlin.math.abs(it.x-20f)}
        assertEquals(31f,middle.y,.1f)
        assertEquals(2f,plan.points.last().y,.01f)
        assertTrue(plan.points.maxBy{it.y}.x<50f)
    }
}
