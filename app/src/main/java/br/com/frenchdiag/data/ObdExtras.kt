package br.com.frenchdiag.data

/**
 * Leituras OBD-II padrão (somente leitura): prontidão dos monitores, VIN, falhas pendentes/permanentes
 * e quadro congelado. Funções puras sobre a resposta bruta do ELM; ainda não ligadas à interface.
 */
object ObdExtras {
    data class Monitor(val name:String,val complete:Boolean)
    data class Readiness(val milOn:Boolean,val storedCodes:Int,val compressionIgnition:Boolean,val monitors:List<Monitor>)

    private val SPARK=listOf("Catalisador","Catalisador aquecido","Sistema evaporativo","Ar secundário","Ar-condicionado","Sensor de O2","Aquecedor do sensor de O2","EGR/VVT")
    private val COMPRESSION=listOf("Catalisador NMHC","Pós-tratamento NOx/SCR",null,"Pressão de sobrealimentação",null,"Sensor de gases de escape","Filtro de partículas","EGR/VVT")
    private fun bit(value:Int,index:Int)=((value shr index) and 1)==1
    private fun String.hexBytes()=chunked(2).mapNotNull{it.toIntOrNull(16)}

    /** Resposta ao PID 01 01. Retorna só os monitores que o veículo declara suportar. */
    fun readiness(raw:String):Readiness? {
        val b=Obd.bytes(raw,"4101") ?: return null
        if(b.size<4)return null
        val a=b[0];val second=b[1];val supported=b[2];val incomplete=b[3]
        val diesel=bit(second,3)
        val monitors=mutableListOf<Monitor>()
        listOf("Falhas de ignição" to 0,"Sistema de combustível" to 1,"Componentes" to 2).forEach{(name,i)->
            if(bit(second,i))monitors+=Monitor(name,!bit(second,i+4))
        }
        val names=if(diesel)COMPRESSION else SPARK
        for(i in 0..7) {
            val name=names[i] ?: continue
            if(bit(supported,i))monitors+=Monitor(name,!bit(incomplete,i))
        }
        return Readiness(bit(a,7),a and 0x7F,diesel,monitors)
    }

    /** VIN (modo 09, PID 02). Retorna null se não houver 17 caracteres válidos. */
    fun vin(raw:String):String? {
        val messages=Obd.messages(raw).filter{it.startsWith("4902")}
        if(messages.isEmpty())return null
        val bytes=if(messages.size==1)messages[0].drop(4).hexBytes().drop(1) else messages.flatMap{it.drop(6).hexBytes()}
        val text=bytes.map{it.toChar()}.filter{it in '0'..'9' || it in 'A'..'Z'}.joinToString("")
        return text.takeIf{it.length==17 && it.none{c->c in "IOQ"}}
    }

    /**
     * Códigos dos modos 03 (confirmadas), 07 (pendentes) e 0A (permanentes).
     * Em CAN o primeiro byte após o serviço é a contagem; em outros protocolos não existe.
     */
    fun dtcs(raw:String,service:Int,can:Boolean):List<String> {
        val prefix="%02X".format(service+0x40)
        val bytes=Obd.messages(raw).filter{it.startsWith(prefix)}.flatMap{m->m.drop(2).hexBytes().let{if(can)it.drop(1) else it}}
        return bytes.chunked(2).filter{it.size==2 && (it[0]!=0 || it[1]!=0)}.map{decodeDtc(it[0],it[1])}
    }
    fun decodeDtc(high:Int,low:Int):String="%s%d%X%02X".format("PCBU"[(high shr 6) and 3],(high shr 4) and 3,high and 0xF,low)

    /** Quadro congelado (modo 02): valor de um PID, decodificado pelo mesmo parser do modo 01. */
    fun freezeFrameValue(raw:String,pid:String):Double? {
        val b=Obd.bytes(raw,"42"+pid) ?: return null
        val data=b.drop(1)
        if(data.isEmpty())return null
        return Obd.pid("41"+pid+data.joinToString(""){"%02X".format(it)},pid)
    }
    /** Código que gerou o quadro congelado (modo 02, PID 02). */
    fun freezeFrameDtc(raw:String):String? {
        val data=(Obd.bytes(raw,"4202") ?: return null).drop(1)
        if(data.size<2||(data[0]==0&&data[1]==0))return null
        return decodeDtc(data[0],data[1])
    }
}
