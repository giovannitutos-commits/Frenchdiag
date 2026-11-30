package br.com.frenchdiag.data

/** Pure parsers. ELM must use echo off, headers off, spaces off and CAN auto formatting. */
object Obd {
    private val FRAME=Regex("^([0-9A-F]+):\\s*([0-9A-F ]+)$")
    fun messages(raw: String): List<String> {
        val result=mutableListOf<String>()
        var advertised:Int?=null;var next=0;var bad=false;var chunks=mutableListOf<String>()
        fun finish() {
            if(chunks.isNotEmpty()) {
                val payload=chunks.joinToString("")
                // ELM CAN auto-format frames use a six-byte first block then seven-byte blocks.
                val shape=chunks.dropLast(1).withIndex().all{(i,v)->v.length==if(i==0)12 else 14}
                if(!bad && advertised!=null && payload.length==advertised!!*2 && (chunks.size==1 || shape))result+=payload
            }
            chunks=mutableListOf();next=0;bad=false;advertised=null
        }
        for(line in raw.uppercase().replace(">","\n").split('\r','\n')) {
            val text=line.trim();if(text.isEmpty())continue
            val frame=FRAME.matchEntire(text)
            if(frame!=null) {
                val index=frame.groupValues[1].toIntOrNull(16)
                val data=frame.groupValues[2].replace(" ","")
                if(index!=next || data.length !in 2..14 || data.length%2!=0)bad=true
                chunks+=data;next++
            } else {
                val compact=text.replace(" ","")
                if(compact.length==3 && compact.all{it in "0123456789ABCDEF"}) {finish();advertised=compact.toInt(16)}
                else {finish();if(compact.length>=2 && compact.length%2==0 && compact.all{it in "0123456789ABCDEF"})result+=compact}
            }
        }
        finish();return result
    }
    fun bytes(raw: String, prefix: String): List<Int>? {
        val message = messages(raw).firstOrNull { it.startsWith(prefix) } ?: return null
        return message.drop(prefix.length).chunked(2).mapNotNull { it.toIntOrNull(16) }
    }
    fun pid(raw: String, pid: String): Double? {
        val b = bytes(raw, "41$pid") ?: return null
        val a = b.getOrNull(0) ?: return null
        return when (pid) {
            "0C" -> b.getOrNull(1)?.let { (256 * a + it) / 4.0 }
            "0D" -> a.toDouble()
            "05", "0F" -> (a - 40).toDouble()
            "04", "11", "2F" -> a * 100.0 / 255
            "0B" -> a.toDouble()
            "10" -> b.getOrNull(1)?.let { (256 * a + it) / 100.0 }
            "5E" -> b.getOrNull(1)?.let { (256 * a + it) * 0.05 }
            "42" -> b.getOrNull(1)?.let { (256 * a + it) / 1000.0 }
            else -> null
        }
    }
    fun supported(raw: String, base: Int): Set<String>? {
        val bytes=bytes(raw, "41${base.toString(16).uppercase().padStart(2,'0')}") ?: return null
        if(bytes.size<4) return null
        return (1..32).filter { offset -> ((bytes[(offset-1)/8] shr (7-(offset-1)%8)) and 1)==1 }
            .map { (base+it).toString(16).uppercase().padStart(2,'0') }.toSet()
    }
    fun dtcs(raw: String, can: Boolean = true): List<String>? {
        val responses = messages(raw).filter { it.startsWith("43") }
        if (responses.isEmpty()) return null
        val result = mutableListOf<String>()
        for (message in responses) {
            val payload = message.drop(2)
            val data = if (can) {
                val count = payload.take(2).toIntOrNull(16) ?: return null
                if (payload.length < 2 + count * 4) return null
                payload.drop(2).take(count * 4)
            } else payload
            for (code in data.chunked(4)) {
                if (code.length != 4) return null
                if (code == "0000") continue
                val v = code.toInt(16)
                result += "${"PCBU"[(v shr 14) and 3]}${(v shr 12) and 3}${(v and 0xfff).toString(16).uppercase().padStart(3, '0')}"
            }
        }
        return result.distinct()
    }
}

data class Metric(val id: String, val title: String, val unit: String, val max: Float, val hint: String)
val metrics = listOf(
    Metric("0C", "Rotação", "rpm", 6000f, "Rotação do motor"),
    Metric("05", "Arrefecimento", "°C", 130f, "Temperatura do líquido"),
    Metric("0D", "Velocidade", "km/h", 200f, "Velocidade informada pela ECU"),
    Metric("04", "Carga do motor", "%", 100f, "Carga calculada"),
    Metric("42", "Tensão da ECU", "V", 16f, "Tensão do módulo de controle"),
    Metric("0F", "Admissão", "°C", 100f, "Temperatura do ar admitido"),
    Metric("0B", "Pressão MAP", "kPa", 255f, "Pressão absoluta do coletor"),
    Metric("10", "Fluxo de ar", "g/s", 100f, "Sensor de massa de ar"),
    Metric("11", "Borboleta", "%", 100f, "Posição absoluta"),
    Metric("2F", "Combustível", "%", 100f, "Nível informado pela ECU"),
    Metric("5E", "Vazão de combustível", "l/h", 50f, "Consumo horário informado pela ECU")
)
