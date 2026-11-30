package br.com.frenchdiag.data

/** Offline educational notes. Causes are hypotheses, never a replacement diagnosis. */
data class DtcGuidance(val meaning:String,val causes:String,val check:String)
object DtcGuide {
    const val source="https://mundothp.wordpress.com/2019/02/06/principais-codigos-de-erro-no-thp/"
    fun normalize(raw:String):String? = Regex("(?i)(?<![A-Z0-9])[PBCU][0-9A-F]{4}(?![0-9A-F])").find(raw)?.value?.uppercase(java.util.Locale.ROOT)
    fun lookup(raw:String,engine:Boolean,thpProfile:Boolean=false):DtcGuidance? {
        val code=normalize(raw) ?: return null
        // These notes are scoped to engine powertrain faults; never reinterpret another module.
        if(!engine)return null
        if(thpProfile && code in setOf("P1336","P1337","P1338","P1339","P1340")){
            val cylinder=mapOf("P1337" to 1,"P1338" to 2,"P1339" to 3,"P1340" to 4)[code]
            return DtcGuidance(if(cylinder==null)"Falha de combustão com possível impacto no catalisador." else "Falha de combustão no cilindro $cylinder com possível impacto no catalisador.","Ignição, injeção, alimentação, compressão ou entrada de ar.","Confirme o subtipo e a numeração dos cilindros na documentação do motor. Evite exigir o motor enquanto houver falha de combustão.")
        }
        return when(code){
            "P0087"->DtcGuidance("Pressão de combustível abaixo do solicitado.","Alimentação de baixa pressão insuficiente, bomba de alta, regulagem, sensor ou fiação.","Compare pressão solicitada e medida e verifique também a alimentação de baixa; o código sozinho não condena a bomba de alta.")
            "P0088"->DtcGuidance("Pressão de combustível acima do solicitado.","Regulagem da pressão, sinal do sensor ou circuito elétrico.","Compare a leitura com a referência da ECU e confira o circuito antes de substituir componentes.")
            "P0192","P0193"->DtcGuidance("Sinal elétrico do sensor de pressão de combustível fora da faixa.","Sensor, conectores, chicote, alimentação de referência ou aterramento.","Confira o subtipo, a tensão de referência e o sinal do sensor; não interprete um defeito elétrico como prova de pressão real inadequada.")
            "P0130"->DtcGuidance("Problema no sinal da sonda de oxigênio antes do catalisador.","Sonda, conector, chicote ou alimentação do circuito.","Verifique a definição específica da ECU e o sinal da sonda antes de substituir o componente.")
            "P0171"->DtcGuidance("Mistura com excesso de ar em relação ao combustível.","Entrada de ar não medida, alimentação insuficiente ou leitura incorreta dos sensores.","Confira correções de mistura, estanqueidade da admissão e pressão de combustível.")
            "P0172"->DtcGuidance("Mistura com excesso de combustível em relação ao ar.","Injetor, pressão de combustível, purga do cânister ou leitura incorreta de sensores.","Compare correções de mistura e condições registradas no momento da falha.")
            "P0299"->DtcGuidance("Pressão de turbo abaixo da esperada.","Vazamento na pressurização, comando da wastegate, válvula de alívio ou medição incorreta.","Compare pressão solicitada e medida usando a mesma referência; inspecione mangueiras e comandos do turbo.")
            "P0234"->DtcGuidance("Pressão de turbo acima da esperada.","Controle da wastegate, atuador, eletroválvula ou sinal de pressão.","Verifique o controle de pressão e os dados da falha antes de atribuir o problema à turbina.")
            "P0016"->DtcGuidance("Sinais de rotação e comando de admissão não concordam.","Sincronismo mecânico, controle do comando, sensor ou fiação.","Confira o sincronismo e os sinais conforme o procedimento da motorização.")
            "P0011","P0012","P000A"->DtcGuidance("O comando de admissão não acompanha a posição esperada.","Condição ou pressão do óleo, eletroválvula, defasador ou sincronismo.","Verifique o óleo especificado e compare posição solicitada e medida do comando.")
            "P0300","P0301","P0302","P0303","P0304"->DtcGuidance(if(code=="P0300")"Combustão irregular sem cilindro determinado."else"Combustão irregular no cilindro ${code.last()}.","Velas, bobinas, injeção, alimentação de combustível, compressão ou entrada de ar.","Use os contadores e as condições da falha para investigar; confirme a numeração dos cilindros na documentação do motor.")
            "P0420"->DtcGuidance("Eficiência do catalisador abaixo do limite monitorado.","Catalisador, vazamento no escape, sondas ou consequência de falhas de combustão.","Resolva falhas de mistura/combustão e confira sondas e escape antes de substituir o catalisador.")
            "P0597","P0598","P0599"->DtcGuidance("Problema elétrico no comando do termostato.","Conector, chicote, alimentação ou atuador do termostato.","Verifique a instalação elétrica e a temperatura real; a descrição específica depende do subtipo.")
            "P0562","P0563"->DtcGuidance(if(code=="P0562")"Tensão elétrica abaixo da faixa esperada."else"Tensão elétrica acima da faixa esperada.","Bateria, alternador, conexões ou aterramentos.","Meça tensão e queda de tensão nas condições em que o código foi registrado.")
            "P0524"->DtcGuidance("A ECU registrou pressão de óleo insuficiente.","Nível ou especificação do óleo, lubrificação, controle de pressão ou medição.","Com aviso de pressão de óleo, pare o motor em local seguro e confirme a pressão por procedimento técnico.")
            else->null
        }
    }
}
