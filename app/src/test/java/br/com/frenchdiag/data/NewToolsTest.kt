package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewToolsTest {
    @Test fun freezeFrameNeverConfusesLiveDataAndDistinguishesMissingFrame() {
        assertNull(FreezeFrame.code("NO DATA"));assertNull(FreezeFrame.code("43010133"))
        assertEquals("",FreezeFrame.code("4202000000"));assertEquals("P0133",FreezeFrame.code("4202000133"))
        assertNull(FreezeFrame.value("410C0CA8","0C"));assertNull(FreezeFrame.value("420C010CA8","0C"))
        assertEquals(810.0,FreezeFrame.value("420C000CA8","0C")!!,.001)
        assertEquals(100.0,FreezeFrame.value("4205008C","05")!!,.001)
        assertEquals(1.0,Obd.pid("415E0014","5E")!!,.001)
    }
    @Test fun tripIntegratesOnlyCoveredIntervalsAndCalibratesFuel() {
        val a=TripAccumulator(Trip(profile="OBD-II",factor=1.2))
        a.sample(0,60.0,6.0);var t=a.sample(1000,60.0,6.0)
        assertEquals(60.0/3600,t.km,.00001);assertEquals(7.2/3600,t.liters,.00001)
        for(i in 2..10)t=a.sample(i*1000L,60.0,6.0)
        assertEquals(12.0,t.consumption!!,.001)
        t=a.sample(20000,60.0,null);assertNull(t.consumption)
        assertEquals(1.0/6,t.km,.00001)
        t=a.sample(21000,null,null);assertEquals(10000L,t.distanceMs)
    }
    @Test fun zeroSpeedMissingFuelAndInvalidGpsAreNotFabricated() {
        val a=TripAccumulator(Trip(profile="test"));a.sample(0,0.0,null);val t=a.sample(1000,0.0,null)
        assertNull(t.consumption);assertEquals(0L,t.fuelMs)
        assertTrue(a.location(Double.NaN,0.0,1f,0).route.isEmpty())
        assertTrue(a.location(0.0,0.0,100f,0).route.isEmpty())
        assertEquals(1,a.location(-23.0,-46.0,10f,0).route.size)
        assertEquals(1,a.location(-23.1,-46.1,10f,1000).route.size)
    }
    @Test fun persistentTripsAndWorkshopCapturesRoundTripWithHonestComparison() {
        val dir=kotlin.io.path.createTempDirectory().toFile()
        try {
            val trip=Trip(profile="MED17_4_2",ended=42,route=listOf(RoutePoint(-23.0,-46.0,20)))
            val trips=TripStore(File(dir,"trips.json"));trips.save(listOf(trip));assertEquals(trip,trips.load().single())
            val c=WorkshopCapture(at=1,vehicle="Carro A",profile="OBD-II",stage="Antes",source="Leituras ao vivo",codes=listOf("P0133"),values=(1..70).map{ReportValue("Leitura $it",it.toDouble(),"°C")})
            val after=c.copy(id="second",at=2,stage="Depois",codes=emptyList())
            val store=WorkshopStore(File(dir,"workshop.json"));store.save(listOf(c,after));assertEquals(listOf(c,after),store.load())
            assertTrue(WorkshopPdf.compatible(c,after));assertFalse(WorkshopPdf.compatible(c,after.copy(vehicle="Carro B")))
            val text=WorkshopPdf.lines(after,c).joinToString();assertTrue(text.contains("Não retornaram: P0133"));assertFalse(text.contains("corrigido"))
        }finally{dir.deleteRecursively()}
    }
}
