package br.com.frenchdiag.data

/** Traduz mensagens técnicas de falha de conexão em uma orientação curta. Retorna null se não houver dica conhecida. */
fun friendlyConnectionHint(message:String?):String? {
    val text=message?.lowercase() ?: return null
    return when {
        "não possui bluetooth" in text -> "Este aparelho não tem Bluetooth. Use um adaptador Wi‑Fi."
        "ative o bluetooth" in text -> "Ative o Bluetooth do celular e toque em Conectar de novo."
        "conecte o celular à rede" in text -> "Abra as configurações de Wi‑Fi e entre na rede do adaptador. Se o Android avisar que não há internet, mantenha a conexão."
        "não foi possível conectar por bluetooth" in text -> "Confira se o adaptador está pareado e firme na porta OBD2, com a ignição ligada, e se nenhum outro aplicativo está usando o adaptador."
        "ecu não respondeu" in text || "tabela obd-ii incompleta" in text -> "O adaptador respondeu, mas o carro não. Ligue a ignição (não precisa ligar o motor), espere alguns segundos e tente de novo."
        "não respondeu a" in text || "conexão encerrada" in text || "adaptador desconectado" in text -> "O adaptador parou de responder. Confira se está bem encaixado, afaste-se de interferências e tente reconectar."
        "rejeitou at" in text || "não se identificou" in text -> "O adaptador não aceitou a configuração inicial. Desconecte-o da porta OBD2 por alguns segundos, encaixe de novo e tente outra vez."
        else -> null
    }
}
