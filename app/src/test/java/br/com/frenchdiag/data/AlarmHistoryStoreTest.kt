package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class AlarmHistoryStoreTest {
    @Test fun atomicPersistenceRetainsEventContextAndUnit() {
        val directory=kotlin.io.path.createTempDirectory().toFile()
        try {
            val file=File(directory,"history.json");val store=AlarmHistoryStore(file)
            assertTrue(store.load().isEmpty())
            val r=AlarmRecorder();r.update("MED17_4_2",false,mapOf("Coolant" to AlarmRule(true,100.0)),mapOf("Coolant" to Reading(103.0,"",1000)),mapOf("Coolant" to "℃"),true,1000,5000)
            store.save(r.events);assertEquals(r.events,AlarmHistoryStore(file).load())
            store.save(emptyList());assertTrue(store.load().isEmpty())
        }finally{directory.deleteRecursively()}
    }
}
