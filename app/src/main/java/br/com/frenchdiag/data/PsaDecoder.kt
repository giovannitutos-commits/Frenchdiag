package br.com.frenchdiag.data

import java.util.Locale
import kotlin.math.floor

/** Canonical representation matches original descriptors: one length byte followed by payload. */
object PsaDecoder {
    fun body(raw:String,command:String,allowPsaLocalIdFF:Boolean=false):String? {
        if(command.length<2)return null
        val service=command.take(2).toIntOrNull(16) ?: return null
        val positive=(service+0x40).toString(16).uppercase().padStart(2,'0')
        val prefix=positive+when(command.take(2)){"21"->command.substring(2,4);"22"->command.substring(2,6);"19"->command.substring(2,4);else->""}
        // Certain PSA/KWP local-data blocks return FF instead of echoing the requested local ID.
        // Permit it only for an explicitly selected telemetry read, never for ECU identification or UDS DIDs.
        val masked=allowPsaLocalIdFF && service==0x21 && Regex("21[0-9A-F]{2}8001").matches(command.uppercase()) && command.substring(2,4) !in listOf("80","FE")
        fun matches(payload:String)=payload.startsWith(prefix) || masked && payload.startsWith("61FF")
        return Obd.messages(raw).firstNotNullOfOrNull { line->
            when {
                matches(line)->line
                line.length>2 && line.take(2).toInt(16)==line.length/2-1 && matches(line.drop(2))->line.drop(2)
                else->null
            }
        }
    }
    fun canonical(raw:String,command:String,allowPsaLocalIdFF:Boolean=false):String?=body(raw,command,allowPsaLocalIdFF)?.let{ "%02X".format((it.length/2) and 255)+it }
    private fun rounded(v:Double)=floor(v+.5)
    private fun swap(v:Long)=((v and 255) shl 8)+((v and 65280) shr 8)
    private fun interpolate(value:Double,x:DoubleArray,y:DoubleArray):Double {
        val i=when {value<=x[0]->0;value>=x.last()->x.size-2;else->(0 until x.size-1).first{value<=x[it+1]}}
        return y[i]+(value-x[i])*(y[i+1]-y[i])/(x[i+1]-x[i])
    }
    fun decode(p:PsaParam,canonical:String,time:Long,softwareVersion:Int?=null):Reading? {
        if(p.start<0 || p.end<=p.start || p.end>canonical.length)return null
        val text=canonical.substring(p.start,p.end)
        if(p.kind=="text")return Reading(null,text,time)
        // Reject unavailable unsigned fields; preserve signed two's-complement -1 and the 61FF header.
        if(text.isEmpty() || (text.length>=2 && text.all{it.uppercaseChar()=='F'} && p.transform !in listOf(12,14,22)))return null
        val raw=text.toLongOrNull(16) ?: return null
        var value=raw*p.scale+p.offset
        if(p.kind=="integer")value=rounded(value)
        value=when(p.transform){
            0,23->value
            1->interpolate(value,doubleArrayOf(200.0,259.0,444.0,591.0,786.0,1045.0,1387.0,1587.0,1807.0,3398.0,3645.0,4092.0,4272.0,4429.0,4561.0,4746.0),doubleArrayOf(120.0,110.0,90.0,80.0,70.0,60.0,50.0,45.0,40.0,10.0,5.0,-5.0,-10.0,-15.0,-20.0,-30.0))
            2->interpolate(value,doubleArrayOf(112.0,181.0,234.0,308.0,410.0,547.0,737.0,986.0,1318.0,1519.0,1738.0,2793.0,3350.0,3848.0,4248.0,4570.0),doubleArrayOf(120.0,100.0,90.0,80.0,70.0,60.0,49.0,40.0,29.0,25.0,19.0,7.0,-4.0,-16.0,-30.0,-40.0))
            3->value-.2
            4->swap(raw)*p.scale+p.offset
            5->value-.25
            6->((value.toInt() shr p.shift) and p.mask).toDouble()
            7->canonical.drop(8).chunked(8).count{it.length>=6 && it.take(6)!="FFFFFF"}.toDouble()
            8->if(value>0)1.0 else 0.0
            11->(text.toLongOrNull(10) ?: return null)*p.scale+p.offset
            12->raw.toShort()*p.scale+p.offset
            14->raw.toByte()*p.scale+p.offset
            16->if(softwareVersion==null)return null else if(softwareVersion>33280)value*.1 else value
            17->if(value==1.0)1.0 else 0.0
            18->value-12.8
            19->value-3276.8
            20->value-19.58
            21->if(value==0.0)1.0 else 0.0
            22->swap(raw).toShort()*p.scale+p.offset
            else->return null
        }
        if(p.style=="learning")return Reading(if(raw.toInt() and p.limit!=0)1.0 else 0.0,if(raw.toInt() and p.limit!=0)"Aprendido"else"Não aprendido",time)
        if(!value.isFinite())return null
        if(p.kind=="integer")value=rounded(value)
        if(p.style=="indicator")value=(value.toInt() and p.limit).toDouble()
        val display=p.enums[value.toInt()] ?: if(p.style=="indicator") {if(value!=0.0)"Ativo" else "Inativo"} else {
            val decimals=if(p.kind=="integer")0 else if(p.scale==.001)3 else if(p.scale==.1)1 else 2
            String.format(br.com.frenchdiag.data.AppText.locale,"%.${decimals}f",value)
        }
        return Reading(value,display,time)
    }
    fun faultCodes(raw:String,command:String,definitions:Map<Int,Pair<String,String>>):List<PsaFault>? {
        val body=body(raw,command) ?: return null
        val data:String;val width:Int
        if(command.startsWith("19")) {if(body.length<6)return null;data=body.drop(6);width=8}
        else {
            if(body.length<4)return null
            val count=body.substring(2,4).toIntOrNull(16) ?: return null
            if(body.length<4+count*6)return null
            data=body.drop(4).take(count*6);width=6
        }
        if(data.length%width!=0)return null
        return data.chunked(width).filter {it.take(6)!="FFFFFF" && it.take(4)!="0000"}.map { item->
            val code=item.take(4).toInt(16)
            val display="${"PCBU"[(code shr 14) and 3]}${(code shr 12) and 3}${(code and 0xfff).toString(16).uppercase().padStart(3,'0')}"
            val definition=definitions[code]
            PsaFault(display,item.takeLast(2),definition?.first ?: "Definição não encontrada para este perfil",definition?.second ?: "",rawCode=if(width==8)item.take(6)else item.take(4),subtype=if(width==8)item.substring(4,6)else "")
        }
    }
}
