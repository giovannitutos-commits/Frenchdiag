package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
class AuditRegressionTest {
    @Test fun rejectsMissingDuplicateOutOfOrderAndWrongLengthFrames() {
        val good="00D\r0:61FF01020304\r1:05060708090A0B"
        assertEquals(listOf("61FF0102030405060708090A0B"),Obd.messages(good))
        for(bad in listOf(good.replace("1:","2:"),good.replace("1:","0:"),good.replace("00D","00E"),good.replace("0:61FF01020304\r","")))assertTrue(Obd.messages(bad).isEmpty())
    }
    @Test fun csvMultilineAndQuotedDelimiterRoundTrip() {
        val store=SessionStore(Files.createTempDirectory("multiline").toFile())
        // A multiline display cannot split one sample into separate rows.
        val source="timestamp,parameter,value,display\n1000,\"a;b;c\",12,\"first\nsecond, \"\"quoted\"\"\"\n"
        val f=store.importText(source)
        assertEquals(1,store.stats(f.name).single().count)
        assertEquals("first\nsecond, \"quoted\"",store.samples(f.name).single()[6])
        assertEquals(source,java.io.File(f.parentFile,f.nameWithoutExtension+".original").readText())
    }
    @Test fun excludesAgeMetadataAndRetainsUnitsAndText() {
        val store=SessionStore(Files.createTempDirectory("legacy").toFile())
        val f=store.importText("time;Revs [rpm];idade_ms;Gear\n10:00;800;63;N\n")
        assertEquals(1,store.stats(f.name).size)
        assertEquals("rpm",store.stats(f.name).single().unit)
        assertEquals("N",store.samples(f.name).last()[6])
        try{store.importText("time;idade_ms\n10:00;63\n");fail()}catch(_:IllegalArgumentException){}
    }
    @Test fun indexedPageReturnsStableRowsAndSnapshotHash() {
        val store=SessionStore(Files.createTempDirectory("pages").toFile())
        val f=store.importText("timestamp,parameter,value\n"+(0..1300).joinToString("\n"){"$it,RPM,$it"})
        assertEquals("1100",store.samples(f.name,1100,20).first()[0])
        assertEquals(20,store.samples(f.name,1100,20).size)
        val snapshot=store.snapshot(f.name,Files.createTempDirectory("exports").toFile())
        assertArrayEquals(f.readBytes(),snapshot.readBytes())
        assertEquals(64,java.io.File(snapshot.path+".sha256").readText().length)
    }
    @Test fun missingFieldsCannotBecomeMaximumValuesAndSimpleLocalIdsAreStrict() {
        fun parameter(label:String,start:Int,end:Int,scale:Double)=PsaParam(label,label,"21C18001","",start,end,"double","text",scale,6000,0,0,emptyMap(),0,0,1)
        val canonical=PsaDecoder.canonical("61FFFFFFFF","21C18001",true)!!
        assertNull(PsaDecoder.decode(parameter("Revs",6,10,1.0),canonical,0))
        assertNull(PsaDecoder.decode(parameter("Battery",6,8,.1),canonical,0))
        assertNull(PsaDecoder.canonical("61FF0102","21C1",true))
        assertNotNull(PsaDecoder.canonical("61FF0320","21C18001",true))
    }
    @Test fun udsSubtypeRemainsDistinctWhileLookingUpTheBaseDefinition() {
        val faults=PsaDecoder.faultCodes("5902FF1234562812347828","190226",mapOf(0x1234 to ("Descrição" to "Detalhe")))!!
        assertEquals(2,faults.size)
        assertEquals("P1234-56",faults[0].fullCode)
        assertEquals("P1234-78",faults[1].fullCode)
        assertEquals("123456",faults[0].rawCode)
        assertEquals("28",faults[0].status)
        assertEquals("Descrição",faults[0].description)
    }
    @Test fun technicalHelpHasEveryOriginalAssociation() {
        val path=java.io.File(System.getProperty("catalogDir"),"help.json.bin")
        val data=org.json.JSONArray(java.util.zip.GZIPInputStream(path.inputStream()).reader().use{it.readText()})
        assertEquals(3067,data.length())
        assertEquals(437,(0 until data.length()).map{data.getJSONObject(it).getString("text")}.toSet().size)
    }
    @Test fun largeImportStreamsBeyondOldTwentyMegabyteLimit() {
        val store=SessionStore(Files.createTempDirectory("large-csv").toFile())
        val input=object:java.io.InputStream(){
            var index=0;var position=0;var bytes="timestamp,parameter,value,display\n".toByteArray()
            override fun read():Int {
                if(position>=bytes.size){if(index>=90000)return -1;bytes=("${index++},RPM,1000,\""+"x".repeat(280)+"\"\n").toByteArray();position=0}
                return bytes[position++].toInt() and 255
            }
        }
        val f=store.importStream(input)
        assertTrue(java.io.File(f.parentFile,f.nameWithoutExtension+".original").length()>20_000_000)
        assertEquals(90000,store.stats(f.name).single().count)
        assertEquals("85000",store.samples(f.name,85000,20).first()[0])
    }
    @Test fun filteredPagesDoNotRepeatRowsWhenTheFirstMatchIsFarIntoTheFile() {
        val store=SessionStore(Files.createTempDirectory("filtered").toFile())
        val f=store.importText("timestamp,parameter,value\n"+(0..1500).joinToString("\n"){"$it,RPM,$it"})
        val page=store.page(f.name,0,200,1000,1500)
        assertEquals("1000",page.rows.first()[0])
        val next=store.page(f.name,page.nextOffset,200,1000,1500)
        assertEquals("1200",next.rows.first()[0])
        assertTrue(page.hasMore)
    }
    @Test fun textOnlyGearAndValuesWithUnitsRemainRealChannels() {
        val store=SessionStore(Files.createTempDirectory("typed").toFile())
        val gears=store.importText("time;Gear;Gear.idade_ms\n10:00;P;100\n10:01;D;200\n")
        assertEquals(listOf("P","D"),store.samples(gears.name).map{it[6]})
        assertTrue(store.stats(gears.name).isEmpty())
        val voltage=store.importText("time;Battery;idade_ms\n10:00;12,1 V;20\n")
        val stat=store.stats(voltage.name).single();assertEquals(12.1,stat.average,.001);assertEquals("V",stat.unit)
    }
    @Test fun statisticsNeverCombineDifferentUnitsAndPeriodsUseAcquisitionTime() {
        val store=SessionStore(Files.createTempDirectory("units").toFile())
        val f=store.importText("timestamp,profile,parameter,value,unit,sample_timestamp\n1000,P,Pressão,1,bar,900\n1000,P,Pressão,100,kPa,1100\n")
        assertEquals(2,store.stats(f.name).size)
        assertEquals("bar",store.stats(f.name,800,1000).single().unit)
        assertEquals("kPa",store.stats(f.name,1001,1200).single().unit)
    }
}
