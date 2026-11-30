package br.com.frenchdiag.data

import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

data class SavedLayout(val profile:String,val pinned:List<String>,val formats:Map<String,String>,val panel:PanelConfig,
    val meters:MeterSettings,val fullShift:FullShiftSettings,val shift:ShiftSettings,val appearance:AppAppearance,
    val theme:String,val dynamic:Boolean,val graphKeys:List<String>,val celsius:Boolean,val km:Boolean,val pressureUnit:String,val carFavorites:List<String>?=null)
object LayoutFileCodec {
    const val MAX_BYTES=80*1024*1024
    private fun portableTone(uri:String)=uri.takeIf{it.startsWith("builtin:") && it.length<80}.orEmpty()
    private fun portablePanel(p:PanelConfig):PanelConfig=p.copy(alarms=p.alarms.mapValues{(_,v)->v.copy(soundUri=portableTone(v.soundUri))},landscape=p.landscape?.let{portablePanel(it)})
    fun snapshot(s:DashboardState):SavedLayout {
        val available=panelParameters(s).map{it.label}.toSet()+AutomaticTransmission.SELECTOR
        return SavedLayout(s.activeProfile?.name ?: s.selectedProfile,
            (if(s.selectionSaved)s.pinned else panelParameters(s).take(12).map{it.label}).filter{it in available},
            s.formats.filterKeys{it in available},portablePanel(PanelCodec.decode(PanelCodec.encode(s.panel))),s.meters,s.fullShift.copy(soundUri=portableTone(s.fullShift.soundUri)),s.shift,
            AppearanceCodec.sanitize(s.appearance),s.theme,s.dynamic,s.graphKeys,s.celsius,s.km,s.pressureUnit)
    }
    fun encode(s:SavedLayout)=JSONObject().apply {
        put("format","FrenchDiag.layout");put("version",1);put("profile",s.profile)
        if(s.carFavorites!=null)put("carFavorites",JSONArray(s.carFavorites))
        put("pinned",JSONArray(s.pinned));put("formats",JSONObject(s.formats));put("panel",JSONObject(PanelCodec.encode(s.panel)))
        if(s.meters.landscapeSlots!=null)put("metersLandscape",JSONArray(MeterCodec.encode(MeterSettings(s.meters.landscapeSlots))));put("meters",JSONArray(MeterCodec.encode(s.meters.copy(landscapeSlots=null))));put("fullShift",JSONObject(FullShift.encode(s.fullShift)))
        put("shift",JSONObject().put("enabled",s.shift.enabled).put("target",s.shift.target).put("lead",s.shift.lead).put("scale",s.shift.scale).put("widthPercent",s.shift.widthPercent).put("compact",s.shift.compact).put("cameraContour",s.shift.cameraContour).put("portraitRpm",JSONObject(RpmPlacementCodec.encode(s.shift.portraitRpm))).put("landscapeRpm",JSONObject(RpmPlacementCodec.encode(s.shift.landscapeRpm))))
        put("appearance",JSONObject(AppearanceCodec.encode(s.appearance)));put("theme",s.theme);put("dynamic",s.dynamic)
        put("graphKeys",JSONArray(s.graphKeys));put("celsius",s.celsius);put("km",s.km);put("pressureUnit",s.pressureUnit)
    }.toString(2)
    fun read(input:InputStream):SavedLayout {
        val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
        while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=MAX_BYTES){"Arquivo muito grande."};out.write(buffer,0,n)}
        val text=Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(out.toByteArray())).toString()
        return decode(text)
    }
    fun decode(text:String):SavedLayout {
        require(text.toByteArray(Charsets.UTF_8).size<=MAX_BYTES){"Arquivo muito grande."}
        var depth=0;var quoted=false;var escaped=false
        for(c in text){if(quoted){if(escaped)escaped=false else if(c=='\\')escaped=true else if(c=='"')quoted=false}else when(c){'"'->quoted=true;'[','{'->{depth++;require(depth<=20){"Estrutura inválida."}};']','}'->depth--}}
        val j=JSONObject(text.removePrefix("\uFEFF"))
        require(j.getString("format")=="FrenchDiag.layout" && j.getDouble("version")==1.0){"Formato de layout não suportado."}
        fun bound(v:Any?,level:Int=0){require(level<=20);when(v){is JSONObject->{require(v.length()<=512);v.keys().forEach{k->require(k.length<=128);bound(v.get(k),level+1)}};is JSONArray->{require(v.length()<=512);for(i in 0 until v.length())bound(v.get(i),level+1)};is String->require(v.length<=4096)}}
        bound(j)
        val profile=j.getString("profile");require(Regex("[A-Za-z0-9_.-]{1,80}").matches(profile))
        fun strings(key:String):List<String>{val a=j.getJSONArray(key);return (0 until a.length()).map{a.getString(it).also{v->require(v.isNotBlank() && v.length<=128)}}.distinct()}
        fun same(a:Any?,b:Any?):Boolean=when {
            a is JSONObject && b is JSONObject->a.keys().asSequence().toSet()==b.keys().asSequence().toSet() && a.keys().asSequence().all{same(a.get(it),b.get(it))}
            a is JSONArray && b is JSONArray->a.length()==b.length() && (0 until a.length()).all{same(a.get(it),b.get(it))}
            a is Number && b is Number->a.toDouble().isFinite() && a.toDouble()==b.toDouble()
            else->a==b
        }
        val p=j.getJSONObject("panel")
        // Validate the old representation before migrating individual size locks.
        // Only the newly introduced lock field may be absent in an older layout.
        fun addLockField(panel:JSONObject){
            if(!panel.has("vacuumEnabled"))panel.put("vacuumEnabled",JSONObject())
            if(!panel.has("sizeLocks"))panel.put("sizeLocks",JSONArray())
            panel.optJSONObject("alarms")?.let{alarms->alarms.keys().forEach{key->alarms.optJSONObject(key)?.let{if(!it.has("visualStyle"))it.put("visualStyle","MESSAGE");if(!it.has("borderColor"))it.put("borderColor","#FF3B30");if(!it.has("borderBands"))it.put("borderBands",JSONObject.NULL)}}}
            panel.optJSONObject("landscape")?.let{addLockField(it)}
        }
        val compatible=JSONObject(p.toString()).also{addLockField(it)}
        val validated=PanelCodec.decodeWithoutSizeMigration(p.toString())
        require(same(compatible,JSONObject(PanelCodec.encode(validated)))){"Painel inválido."}
        val panel=PanelCodec.decode(p.toString())
        val m=j.getJSONArray("meters");for(i in 0 until m.length()){val slot=m.getJSONObject(i);if(!slot.has("valuePosition"))slot.put("valuePosition",JSONObject.NULL);if(!slot.has("unitPosition"))slot.put("unitPosition",JSONObject.NULL);if(!slot.has("custom"))slot.put("custom",MeterCustom().json());if(!slot.has("pointCount"))slot.put("pointCount",9);if(!slot.has("minorTicks"))slot.put("minorTicks",4);if(!slot.has("segmentCount"))slot.put("segmentCount",24);if(!slot.has("scalePoints"))slot.put("scalePoints",JSONArray());if(!slot.has("showTicks"))slot.put("showTicks",true);if(!slot.has("showNumbers"))slot.put("showNumbers",true);if(!slot.has("showValue"))slot.put("showValue",true);if(!slot.has("showFace"))slot.put("showFace",true);if(!slot.has("showRim"))slot.put("showRim",true);if(!slot.has("showTrack"))slot.put("showTrack",true);if(!slot.has("showStatus"))slot.put("showStatus",true);if(!slot.has("showThemeLogo"))slot.put("showThemeLogo",true);if(!slot.has("indicator"))slot.put("indicator","auto");if(!slot.has("imageData"))slot.put("imageData","");if(!slot.has("imageFront"))slot.put("imageFront",false);if(!slot.has("imageScale"))slot.put("imageScale",1.0);if(!slot.has("imageX"))slot.put("imageX",.5);if(!slot.has("imageY"))slot.put("imageY",.5);if(!slot.has("imageAlpha"))slot.put("imageAlpha",1.0);if(!slot.has("scaleSize"))slot.put("scaleSize",1.0);if(!slot.has("showIcon"))slot.put("showIcon",true);if(!slot.has("iconX"))slot.put("iconX",.5);if(!slot.has("iconY"))slot.put("iconY",.18);if(!slot.has("iconScale"))slot.put("iconScale",1.0);if(!slot.has("portraitPlacement"))slot.put("portraitPlacement",JSONObject.NULL);if(!slot.has("landscapePlacement"))slot.put("landscapePlacement",JSONObject.NULL);if(!slot.has("label"))slot.put("label","");if(!slot.has("showUnit"))slot.put("showUnit",true);if(!slot.has("showAge"))slot.put("showAge",false);if(!slot.has("showVacuum"))slot.put("showVacuum",false);if(!slot.has("vacuumReferenceMbar"))slot.put("vacuumReferenceMbar",1013.25);if(!slot.has("valueSp"))slot.put("valueSp",0);if(!slot.has("titleSp"))slot.put("titleSp",14);if(!slot.has("unitSp"))slot.put("unitSp",13);if(!slot.has("thickness"))slot.put("thickness",1.0);if(!slot.has("style"))slot.put("style","arc");if(!slot.has("size"))slot.put("size",1.0);if(!slot.has("showTitle"))slot.put("showTitle",true);if(!slot.has("showScale"))slot.put("showScale",true)};val portraitMeters=MeterCodec.decode(m.toString());require(MeterCodec.valid(portraitMeters) && same(m,JSONArray(MeterCodec.encode(portraitMeters)))){"Medidores inválidos."}
        val meters=if(j.has("metersLandscape"))portraitMeters.copy(landscapeSlots=MeterCodec.decodeStrict(j.getJSONArray("metersLandscape").toString()).slots)else portraitMeters
        val f=j.getJSONObject("fullShift");val full=FullShift.decode(f.toString());require(FullShift.valid(full) && same(f,JSONObject(FullShift.encode(full)))){"Shiftlight inválido."}
        val a=j.getJSONObject("appearance");if(!a.has("dockTranslucent"))a.put("dockTranslucent",true);if(!a.has("dockOpacity"))a.put("dockOpacity",.72f.toDouble());if(a.optString("dockStyle") in listOf("GLASS","HYPEROS"))a.put("dockStyle","EXPRESSIVE");if(!a.has("dockStyle"))a.put("dockStyle","");a.put("circularHeader",false);if(!a.has("headerGradient"))a.put("headerGradient",false);val appearance=AppearanceCodec.decode(a.toString());require(same(a,JSONObject(AppearanceCodec.encode(appearance)))){"Aparência inválida."}
        fun placement(parent:JSONObject,key:String):RpmPlacement {
            if(!parent.has(key))return RpmPlacement()
            val value=parent.getJSONObject(key)
            require(value.getString("alignment") in listOf("left","center","right")){"Posição de RPM inválida."}
            require(value.get("below") is Boolean){"Posição de RPM inválida."}
            require(value.keys().asSequence().toSet()==setOf("alignment","below")){"Posição de RPM inválida."}
            return RpmPlacement(value.getString("alignment"),value.getBoolean("below"))
        }
        val sh=j.getJSONObject("shift");val shift=ShiftSettings(sh.getBoolean("enabled"),sh.getInt("target"),sh.getInt("lead"),scale=sh.optDouble("scale",1.0).toFloat(),widthPercent=sh.optInt("widthPercent",100),compact=sh.optBoolean("compact",false),cameraContour=sh.optBoolean("cameraContour",false),portraitRpm=placement(sh,"portraitRpm"),landscapeRpm=placement(sh,"landscapeRpm"));require(shift.scale.isFinite() && shift.scale in .6f..1.6f && shift.widthPercent in 25..100);require(shift.target in 500..12000 && shift.lead in 0 until shift.target)
        val formats=j.getJSONObject("formats").let{o->o.keys().asSequence().associateWith{o.getString(it).also{v->require(v in listOf("card","text","bar","progress","icontext","temp","indicator","ecu"))}}}
        val theme=j.getString("theme");require(theme in listOf("Escuro","Claro","Sistema"))
        val pressure=j.getString("pressureUnit");require(pressure in MeasurementUnits.pressureOptions)
        val carFavorites=if(j.has("carFavorites"))strings("carFavorites").also{require(it.size<=6)}else null
        return SavedLayout(profile,strings("pinned"),formats,portablePanel(panel),
            meters,full.copy(soundUri=portableTone(full.soundUri)),shift,appearance,theme,j.getBoolean("dynamic"),strings("graphKeys").take(4),j.getBoolean("celsius"),j.getBoolean("km"),pressure,carFavorites)
    }
}
