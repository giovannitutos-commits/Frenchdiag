package br.com.frenchdiag.data

/** Offline educational notes. Causes are hypotheses, never a replacement diagnosis. */
/** Gravidade orientativa por tipo de falha (não vem da ECU). Nulo = sem classificação validada. */
enum class DtcSeverity(val label:String,val glyph:String,val drive:String){
    INFO("Baixa gravidade","●","Em geral dá para continuar dirigindo com cuidado. Agende a verificação nos próximos dias."),
    ATTENTION("Atenção","▲","Procure uma oficina em breve. Evite acelerações fortes, cargas pesadas e viagens longas até verificar."),
    STOP("Pare com segurança","■","Pare em local seguro assim que possível e não continue dirigindo até a causa ser verificada.")
}
data class DtcGuidance(val meaning:String,val causes:String,val check:String,val severity:DtcSeverity?=null,val description:String="",val solutions:List<String> = emptyList())
object DtcGuide {
    const val source="https://mundothp.wordpress.com/2019/02/06/principais-codigos-de-erro-no-thp/"
    fun normalize(raw:String):String? = Regex("(?i)(?<![A-Z0-9])[PBCU][0-9A-F]{4}(?![0-9A-F])").find(raw)?.value?.uppercase(java.util.Locale.ROOT)
    fun lookup(raw:String,engine:Boolean,thpProfile:Boolean=false):DtcGuidance? {
        val code=normalize(raw) ?: return null
        val note=base(raw,engine,thpProfile) ?: return null
        val extra=extras[code] ?: return note
        return note.copy(severity=extra.severity,description=extra.description,solutions=extra.solutions)
    }
    private fun base(raw:String,engine:Boolean,thpProfile:Boolean):DtcGuidance? {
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
            else->generic[code]
        }
    }
    /** Estrutura do código (SAE J2012), útil quando não há orientação específica. Não interpreta o defeito. */
    fun family(raw:String):String? {
        val c=normalize(raw) ?: return null
        val system=when(c[0]){'P'->"Powertrain (motor e transmissão)";'B'->"Carroceria";'C'->"Chassi";else->"Rede de comunicação"}
        val kind=when(c[1]){'0'->"padrão SAE (genérico)";'1'->"específico do fabricante";else->null}
        val group=if(c[0]=='P' && c[1]=='0')when(c[2]){
            '1','2'->"medição de ar e combustível";'3'->"ignição e falhas de combustão";'4'->"controles auxiliares de emissões"
            '5'->"velocidade, marcha lenta e entradas";'6'->"computador e circuitos de saída";'7','8','9'->"transmissão";else->null
        } else null
        return listOf("Sistema: $system",kind?.let{"Tipo: $it"},group?.let{"Grupo: $it"}).filterNotNull().joinToString(" · ")
    }

    private class Extra(val severity:DtcSeverity,val description:String,val solutions:List<String>)
    private fun x(sev:DtcSeverity,description:String,vararg steps:String)=Extra(sev,description,steps.toList())

    private val extras:Map<String,Extra> = buildMap {
        fun add(codes:List<String>,e:Extra){codes.forEach{put(it,e)}}
        add(listOf("P0087"),x(DtcSeverity.ATTENTION,
            "Em motores de injeção direta, uma bomba de alta pressão leva o combustível a pressões muito maiores que as de uma injeção comum. A ECU compara a pressão pedida com a medida no tubo distribuidor (rail). Se a pressão real fica abaixo do pedido por tempo suficiente, o código é registrado. Pode causar perda de potência, partida difícil, falhas de combustão e, em casos graves, o motor apagar.",
            "Confira se há combustível suficiente e se o último abastecimento foi de boa qualidade; combustível contaminado pode causar o problema.",
            "Verifique a bomba de baixa pressão e o filtro: meça a pressão de alimentação que chega à bomba de alta.",
            "Compare pressão solicitada e medida do rail nos dados ao vivo, em marcha lenta e sob carga.",
            "Procure vazamentos e confira a válvula dosadora/regulador da bomba de alta e o conector do sensor.",
            "Só considere trocar a bomba de alta depois de descartar alimentação de baixa pressão, sensor e fiação."))
        add(listOf("P0088"),x(DtcSeverity.ATTENTION,
            "A pressão medida no rail está acima da pedida pela ECU. Por segurança, a central pode limitar a potência. As causas costumam estar no controle da pressão (válvula dosadora) ou no sinal do sensor, e não necessariamente em pressão real excessiva.",
            "Compare a leitura do sensor com a pressão esperada para a condição de uso nos dados ao vivo.",
            "Verifique conector, chicote e alimentação do sensor de pressão do rail.",
            "Inspecione a válvula dosadora/regulador da bomba de alta (pode estar presa ou com defeito elétrico).",
            "Apague o código e confira se volta; se voltar rápido, leve a uma oficina com equipamento de medição."))
        add(listOf("P0192","P0193"),x(DtcSeverity.ATTENTION,
            "O sensor de pressão do rail envia à ECU um sinal elétrico. Em P0192 a tensão está abaixo da faixa esperada e em P0193 está acima. Com o sinal fora da faixa, a central pode usar valores de emergência, com perda de desempenho. O código indica problema no sinal, e não prova que a pressão real esteja errada.",
            "Inspecione o conector do sensor (oxidação, folga, pinos tortos) e o chicote até a ECU.",
            "Meça a tensão de referência e o sinal do sensor conforme o esquema elétrico do veículo.",
            "Confira aterramentos do motor e da central.",
            "Substitua o sensor apenas se alimentação e fiação estiverem corretas e o sinal continuar fora da faixa."))
        add(listOf("P0130"),x(DtcSeverity.INFO,
            "A sonda de oxigênio (lambda) antes do catalisador informa à ECU se a mistura está rica ou pobre. O código indica problema no circuito ou no sinal dessa sonda. Sem um sinal confiável, a central pode corrigir a mistura de forma menos precisa, com aumento de consumo e emissões.",
            "Inspecione o conector e o chicote da sonda, principalmente perto do escapamento (fios derretidos ou rompidos).",
            "Procure vazamento no escapamento antes da sonda, que distorce a leitura.",
            "Observe o sinal da sonda nos dados ao vivo com o motor quente: ele deve oscilar.",
            "Troque a sonda só se fiação e alimentação estiverem corretas e o sinal não responder."))
        add(listOf("P0171"),x(DtcSeverity.ATTENTION,
            "A ECU está injetando mais combustível do que o previsto para compensar ar em excesso (mistura pobre) e chegou ao limite da correção. Pode causar falhas de combustão, marcha lenta irregular e perda de desempenho.",
            "Procure entrada de ar falsa: mangueiras de vácuo, coletor de admissão, juntas e respiros de óleo trincados.",
            "Confira o sensor de fluxo/pressão de ar e se a leitura faz sentido em marcha lenta.",
            "Verifique a pressão de combustível e o estado do filtro e da bomba.",
            "Observe as correções de mistura (curto e longo prazo) nos dados ao vivo: se estiverem muito positivas em marcha lenta e normais em carga, suspeite de ar falso."))
        add(listOf("P0172"),x(DtcSeverity.ATTENTION,
            "A ECU está reduzindo o combustível para compensar excesso dele (mistura rica) e chegou ao limite da correção. Pode aumentar consumo, causar fumaça escura e sujar o catalisador.",
            "Verifique injetores com vazamento e a pressão de combustível acima do normal.",
            "Confira a válvula de purga do cânister (pode ficar aberta) e o sensor de fluxo de ar sujo.",
            "Inspecione filtro de ar entupido e sondas de oxigênio com resposta anormal.",
            "Compare as correções de mistura e as condições registradas no momento da falha."))
        add(listOf("P0299"),x(DtcSeverity.ATTENTION,
            "A pressão de turbo medida está abaixo da pedida pela ECU. O motor perde potência e a central pode entrar em modo de proteção. O vazamento de pressão entre turbina e motor é uma das causas mais comuns.",
            "Inspecione mangueiras, abraçadeiras, intercooler e conexões de pressurização (vazamentos e mangueiras soltas ou rachadas).",
            "Confira o atuador/eletroválvula da wastegate e a válvula de alívio.",
            "Compare pressão solicitada e medida nos dados ao vivo sob aceleração.",
            "Procure folga ou dano na turbina e sinais de óleo no intercooler; consulte uma oficina."))
        add(listOf("P0234"),x(DtcSeverity.ATTENTION,
            "A pressão de turbo medida está acima da pedida pela ECU (sobrepressão). A central pode cortar potência para proteger o motor. Evite acelerações fortes até verificar.",
            "Verifique se a wastegate/atuador não está presa ou desregulada.",
            "Confira a eletroválvula de controle de pressão e as mangueiras de comando.",
            "Verifique o sensor de pressão e sua fiação (um sinal incorreto pode simular sobrepressão).",
            "Consulte uma oficina antes de insistir em condução esportiva."))
        add(listOf("P0016"),x(DtcSeverity.ATTENTION,
            "A ECU compara o sinal do sensor de rotação (virabrequim) com o do comando de válvulas. Quando os dois não concordam, o código é registrado. Pode ser sensor, fiação, controle do comando ou sincronismo mecânico (em alguns motores, folga na corrente ou correia de comando). Evite exigir o motor até verificar.",
            "Confira o nível e a qualidade do óleo, que influenciam o comando variável.",
            "Inspecione sensores de rotação e de comando e seus chicotes e conectores.",
            "Verifique o sincronismo na oficina, conforme o procedimento do fabricante.",
            "Não force o motor se houver ruído de corrente, falhas ou perda de força."))
        add(listOf("P0011","P0012","P000A"),x(DtcSeverity.ATTENTION,
            "O comando de válvulas variável não está na posição que a ECU pediu (P0011 avançado demais, P0012 atrasado demais, P000A resposta lenta). O óleo é o fluido que movimenta o defasador, então nível, tipo e pressão importam. Pode causar marcha lenta irregular, perda de desempenho e consumo maior.",
            "Verifique o nível e a especificação do óleo; troque se estiver velho ou fora da especificação.",
            "Inspecione a eletroválvula do comando e seu conector.",
            "Compare posição pedida e medida do comando nos dados ao vivo.",
            "Se persistir, avalie o defasador e o sincronismo em uma oficina."))
        add(listOf("P0300","P0301","P0302","P0303","P0304"),x(DtcSeverity.ATTENTION,
            "A ECU detectou combustão irregular: P0300 em mais de um cilindro ou sem cilindro definido, e P0301 a P0304 no cilindro indicado. Combustível sem queimar pode danificar o catalisador. Em muitos veículos, a luz de falha do motor piscando indica falha forte: reduza a carga e pare assim que for seguro.",
            "Troque ou inspecione velas e bobinas, começando pelo cilindro indicado; a troca entre cilindros ajuda a localizar o defeito.",
            "Confira injetor, alimentação de combustível e pressão.",
            "Procure entrada de ar falsa e problemas de compressão (teste de compressão na oficina).",
            "Veja os contadores de falha por cilindro e as condições registradas, se disponíveis."))
        add(listOf("P1336","P1337","P1338","P1339","P1340"),x(DtcSeverity.ATTENTION,
            "Falha de combustão que pode afetar o catalisador (no perfil THP, P1337 a P1340 indicam cilindros 1 a 4). Evite exigir o motor enquanto houver falha. Confirme o subtipo e a numeração dos cilindros na documentação do motor.",
            "Inspecione velas e bobinas do cilindro indicado.",
            "Confira injeção e alimentação de combustível.",
            "Verifique entrada de ar e compressão.",
            "Se a luz do motor piscar, reduza a carga e procure uma oficina."))
        add(listOf("P0420"),x(DtcSeverity.INFO,
            "O monitor da ECU concluiu que o catalisador está convertendo menos do que o limite. Costuma ser consequência de outras falhas (combustão, mistura) ou de desgaste do catalisador. Em geral não é urgente, mas pode reprovar em inspeção de emissões.",
            "Resolva antes outras falhas de mistura ou combustão, que podem danificar o catalisador.",
            "Procure vazamentos no escapamento perto das sondas.",
            "Compare o sinal das sondas antes e depois do catalisador nos dados ao vivo.",
            "Troque o catalisador somente depois de descartar essas causas."))
        add(listOf("P0597","P0598","P0599"),x(DtcSeverity.ATTENTION,
            "O termostato de controle eletrônico tem um aquecedor comandado pela ECU. P0597 indica circuito aberto, P0598 sinal baixo e P0599 sinal alto. Um termostato fora de controle pode causar superaquecimento ou motor frio demais. Fique atento ao indicador de temperatura.",
            "Inspecione o conector e o chicote do termostato.",
            "Confira alimentação e aterramento do circuito do atuador.",
            "Observe a temperatura do líquido de arrefecimento nos dados ao vivo.",
            "Troque o termostato só se a parte elétrica estiver correta."))
        add(listOf("P0562"),x(DtcSeverity.ATTENTION,
            "A ECU mediu tensão de alimentação abaixo da faixa esperada. A causa mais comum é bateria fraca ou alternador que não carrega. Uma tensão baixa pode causar falhas diversas e deixar o carro parado.",
            "Meça a tensão da bateria com o motor desligado (cerca de 12,4 a 12,8 V) e com o motor ligado (cerca de 13,5 a 14,5 V).",
            "Inspecione terminais da bateria, cabos e aterramentos (oxidação e mau contato).",
            "Teste a bateria e o alternador em uma oficina ou loja de baterias.",
            "Se a tensão cair com o carro ligado, não faça viagens longas."))
        add(listOf("P0563"),x(DtcSeverity.ATTENTION,
            "A ECU mediu tensão de alimentação acima da faixa esperada. Pode indicar regulador do alternador com defeito ou problema de carga, e tensão alta pode danificar componentes eletrônicos e a bateria.",
            "Meça a tensão com o motor ligado: valores acima de cerca de 15 V indicam carga excessiva.",
            "Teste o alternador e o regulador de tensão.",
            "Inspecione conexões e aterramentos.",
            "Evite rodar muito até corrigir."))
        add(listOf("P0524"),x(DtcSeverity.STOP,
            "A ECU registrou pressão de óleo do motor insuficiente. Rodar sem lubrificação adequada pode causar danos graves e caros ao motor em pouco tempo. Se a luz de pressão de óleo acender, não continue dirigindo.",
            "Pare em local seguro e desligue o motor.",
            "Confira o nível de óleo com o carro em piso plano e o motor frio; complete se estiver baixo, com o óleo especificado.",
            "Verifique vazamentos sob o veículo e a especificação do óleo usado.",
            "Se o nível estiver correto e o aviso persistir, chame um guincho e peça para verificar a pressão de óleo com manômetro."))
    }

    private fun g(meaning:String,causes:String,check:String,sev:DtcSeverity,description:String,vararg steps:String)=DtcGuidance(meaning,causes,check,sev,description,steps.toList())
    private fun group(entries:Map<String,String>,causes:String,check:String,sev:DtcSeverity,description:String,vararg steps:String):Map<String,DtcGuidance> = entries.mapValues{(_,m)->g(m,causes,check,sev,description,*steps)}

    /** Definições padrão SAE J2012 comuns em motores. As causas e soluções são hipóteses, não peças condenadas. */
    private val generic:Map<String,DtcGuidance> = buildMap {
        putAll(group(mapOf("P0101" to "Sinal do medidor de fluxo de ar fora do desempenho esperado.","P0102" to "Sinal do medidor de fluxo de ar baixo.","P0103" to "Sinal do medidor de fluxo de ar alto."),
            "Sensor sujo ou com defeito, entrada de ar falsa, filtro de ar entupido ou fiação.","Confira o filtro de ar, a mangueira de admissão e o conector do sensor.",DtcSeverity.ATTENTION,
            "O medidor de fluxo de ar informa à ECU quanto ar entra no motor, e a central usa isso para dosar o combustível. Com o sinal fora do esperado, o motor pode falhar, perder força ou ter marcha lenta instável.",
            "Verifique se o filtro de ar está limpo e bem encaixado.","Inspecione a mangueira entre o sensor e o coletor (trincas e abraçadeiras soltas).","Verifique o conector e o chicote do sensor.","Limpe o sensor apenas com produto próprio para sensores de fluxo de ar.","Se o sinal continuar incoerente, o sensor pode precisar de troca."))
        putAll(group(mapOf("P0106" to "Sinal do sensor de pressão do coletor fora do desempenho esperado.","P0107" to "Sinal do sensor de pressão do coletor baixo.","P0108" to "Sinal do sensor de pressão do coletor alto."),
            "Sensor, mangueira de vácuo solta ou trincada, vazamento no coletor ou fiação.","Verifique a mangueira de vácuo do sensor e o conector.",DtcSeverity.ATTENTION,
            "O sensor de pressão do coletor (MAP) informa a carga do motor. Um sinal incorreto altera a dosagem de combustível e o ponto de ignição e pode causar perda de desempenho.",
            "Inspecione a mangueira de vácuo e as juntas do coletor.","Confira conector e chicote do sensor.","Compare a leitura nos dados ao vivo com o motor desligado (deve ser próxima da pressão atmosférica).","Troque o sensor se a leitura continuar fora do esperado."))
        putAll(group(mapOf("P0112" to "Sinal do sensor de temperatura do ar de admissão baixo.","P0113" to "Sinal do sensor de temperatura do ar de admissão alto."),
            "Sensor, conector ou chicote.","Verifique o conector do sensor e compare com a temperatura ambiente.",DtcSeverity.INFO,
            "O sensor de temperatura do ar de admissão ajuda a ECU a corrigir a mistura. Um defeito costuma ter efeito pequeno, mas pode piorar consumo e partida a frio.",
            "Inspecione conector e chicote.","Compare a leitura com a temperatura ambiente com o motor frio.","Troque o sensor se a leitura estiver fixa ou absurda."))
        putAll(group(mapOf("P0117" to "Sinal do sensor de temperatura do líquido de arrefecimento baixo.","P0118" to "Sinal do sensor de temperatura do líquido de arrefecimento alto."),
            "Sensor, conector, chicote ou aterramento.","Confira o conector e se a temperatura exibida faz sentido.",DtcSeverity.ATTENTION,
            "A temperatura do líquido de arrefecimento orienta a mistura, a ventoinha e vários controles. Com o sinal incorreto, a ventoinha pode não ligar e o motor superaquecer sem aviso confiável.",
            "Compare a temperatura nos dados ao vivo com a do painel.","Verifique conector e fiação do sensor.","Confira nível do líquido e funcionamento da ventoinha.","Troque o sensor se o sinal estiver errado com fiação correta."))
        putAll(group(mapOf("P0128" to "Líquido de arrefecimento abaixo da temperatura de regulagem do termostato."),
            "Termostato preso aberto, sensor de temperatura ou nível baixo do líquido.","Observe se a temperatura chega ao normal depois de alguns minutos.",DtcSeverity.INFO,
            "A ECU esperava que o motor atingisse a temperatura de trabalho em determinado tempo e isso não ocorreu. Motor frio demais aumenta consumo e desgaste e reduz o aquecimento da cabine.",
            "Confira o nível do líquido de arrefecimento.","Verifique se a temperatura sobe e estabiliza nos dados ao vivo.","Substitua o termostato se ficar preso aberto.","Verifique também o sensor de temperatura."))
        putAll(group(mapOf("P0121" to "Sinal do sensor da borboleta ou pedal fora do desempenho esperado.","P0122" to "Sinal do sensor da borboleta ou pedal baixo.","P0123" to "Sinal do sensor da borboleta ou pedal alto."),
            "Sensor, corpo da borboleta sujo, pedal do acelerador ou fiação.","Inspecione conectores e limpe o corpo da borboleta, se aplicável.",DtcSeverity.ATTENTION,
            "A posição da borboleta ou do pedal do acelerador define quanta potência o motorista pede. Com o sinal incorreto, a ECU pode limitar a potência (modo de emergência) e a resposta do acelerador fica estranha.",
            "Verifique conector e chicote do sensor e do pedal.","Limpe o corpo da borboleta com produto próprio.","Se necessário, faça a readaptação da borboleta com equipamento de diagnóstico.","Troque o sensor ou o pedal apenas se o sinal continuar anormal."))
        putAll(group(mapOf("P0131" to "Sonda de oxigênio antes do catalisador com tensão baixa.","P0132" to "Sonda de oxigênio antes do catalisador com tensão alta.","P0133" to "Sonda de oxigênio antes do catalisador com resposta lenta.","P0134" to "Sonda de oxigênio antes do catalisador sem atividade."),
            "Sonda envelhecida, vazamento no escapamento, fiação ou mistura incorreta.","Verifique vazamentos de escapamento e o conector da sonda.",DtcSeverity.INFO,
            "A sonda de oxigênio informa se a mistura está rica ou pobre. Quando ela está lenta ou sem sinal, a correção da mistura piora, com aumento de consumo e emissões.",
            "Inspecione conector e chicote da sonda.","Procure vazamentos no escapamento antes da sonda.","Compare o sinal com o motor quente: deve oscilar.","Troque a sonda se estiver lenta ou sem sinal com fiação correta."))
        putAll(group(mapOf("P0135" to "Circuito do aquecedor da sonda de oxigênio antes do catalisador com falha."),
            "Aquecedor da sonda, fusível, relé ou fiação.","Verifique o fusível e o conector da sonda.",DtcSeverity.INFO,
            "O aquecedor leva a sonda à temperatura de trabalho rapidamente. Sem ele, a mistura fica menos precisa até o escapamento esquentar.",
            "Confira fusível e alimentação do aquecedor.","Meça a resistência do aquecedor conforme o manual.","Troque a sonda se o aquecedor estiver aberto."))
        putAll(group(mapOf("P0201" to "Circuito do injetor do cilindro 1 com falha.","P0202" to "Circuito do injetor do cilindro 2 com falha.","P0203" to "Circuito do injetor do cilindro 3 com falha.","P0204" to "Circuito do injetor do cilindro 4 com falha."),
            "Injetor, conector, chicote ou driver da ECU.","Inspecione o conector do injetor indicado.",DtcSeverity.ATTENTION,
            "A ECU comanda eletricamente cada injetor. Uma falha no circuito deixa o cilindro sem combustível e pode causar falhas de combustão e danos ao catalisador.",
            "Verifique o conector e o chicote do injetor indicado.","Meça a resistência do injetor.","Confira a alimentação do injetor.","Confirme a numeração dos cilindros na documentação do motor."))
        putAll(group(mapOf("P0217" to "Condição de superaquecimento do motor."),
            "Nível baixo do líquido, ventoinha, termostato, bomba d'água, radiador ou vazamentos.","Pare e desligue o motor em local seguro.",DtcSeverity.STOP,
            "A temperatura do motor passou do limite seguro. Continuar dirigindo pode empenar o cabeçote e causar danos graves. Não abra a tampa do reservatório com o motor quente.",
            "Pare em local seguro e desligue o motor.","Aguarde esfriar antes de abrir o reservatório; confira o nível do líquido.","Verifique vazamentos e o funcionamento da ventoinha.","Não continue dirigindo; chame um guincho se o problema persistir."))
        putAll(group(mapOf("P0325" to "Circuito do sensor de detonação com falha."),
            "Sensor de detonação, conector ou fiação.","Verifique o conector e o torque de fixação do sensor.",DtcSeverity.ATTENTION,
            "O sensor de detonação detecta batidas de pino. Sem ele, a ECU retarda a ignição por segurança, com perda de desempenho e aumento de consumo.",
            "Inspecione o conector e o chicote do sensor.","Confira o aperto do sensor no bloco.","Substitua o sensor se o sinal continuar ausente."))
        putAll(group(mapOf("P0335" to "Circuito do sensor de rotação do virabrequim com falha."),
            "Sensor de rotação, roda fônica, conector ou fiação.","Verifique o conector e a folga entre o sensor e a roda fônica.",DtcSeverity.ATTENTION,
            "O sensor de rotação informa a ECU a velocidade e a posição do motor. Sem esse sinal, o motor pode não pegar ou apagar durante o uso.",
            "Inspecione conector e chicote do sensor.","Verifique sujeira ou danos na roda fônica.","Troque o sensor se o sinal estiver ausente ou irregular.","Evite rodar longe de casa enquanto houver falha."))
        putAll(group(mapOf("P0340" to "Circuito do sensor de posição do comando de válvulas com falha."),
            "Sensor do comando, conector, fiação ou sincronismo.","Verifique o conector e o chicote do sensor do comando.",DtcSeverity.ATTENTION,
            "O sensor do comando ajuda a ECU a saber a fase dos cilindros. Sem ele, a partida pode ficar difícil e o motor pode funcionar em modo de emergência.",
            "Inspecione conector e chicote do sensor.","Confira o sincronismo se houver outros códigos relacionados (como P0016).","Troque o sensor se o sinal continuar ausente."))
        putAll(group(mapOf("P0351" to "Circuito da bobina de ignição do cilindro 1 com falha.","P0352" to "Circuito da bobina de ignição do cilindro 2 com falha.","P0353" to "Circuito da bobina de ignição do cilindro 3 com falha.","P0354" to "Circuito da bobina de ignição do cilindro 4 com falha."),
            "Bobina, conector, chicote, alimentação ou driver da ECU.","Verifique o conector da bobina indicada.",DtcSeverity.ATTENTION,
            "Cada bobina produz a faísca de um cilindro. Com falha no circuito, o cilindro pode deixar de acender, causando falhas de combustão e risco ao catalisador.",
            "Inspecione o conector e o chicote da bobina indicada.","Troque a bobina de posição com a de outro cilindro: se a falha acompanhar a bobina, ela é a causa.","Confira as velas do cilindro.","Confirme a numeração dos cilindros na documentação do motor."))
        putAll(group(mapOf("P0401" to "Fluxo insuficiente de recirculação de gases de escape (EGR)."),
            "Válvula EGR entupida, tubulação obstruída ou comando defeituoso.","Verifique a válvula EGR e as passagens quanto a carbonização.",DtcSeverity.INFO,
            "A EGR leva parte dos gases de escape de volta à admissão para reduzir emissões. Se o fluxo é insuficiente, aumentam as emissões e pode haver detonação.",
            "Inspecione e limpe a válvula EGR e as passagens.","Verifique o comando elétrico e o vácuo da válvula, se aplicável.","Troque a válvula se estiver presa."))
        putAll(group(mapOf("P0442" to "Pequeno vazamento no sistema de controle de emissões evaporativas.","P0455" to "Grande vazamento no sistema de controle de emissões evaporativas."),
            "Tampa do tanque mal fechada ou danificada, mangueiras, válvula de purga ou cânister.","Verifique primeiro a tampa do tanque.",DtcSeverity.INFO,
            "O sistema evaporativo impede que vapores de combustível escapem para o ambiente. O defeito não costuma afetar a dirigibilidade, mas pode causar cheiro de combustível e reprovar em inspeção.",
            "Confira se a tampa do tanque está bem fechada e em bom estado.","Inspecione mangueiras do sistema evaporativo.","Verifique a válvula de purga e o cânister.","Se persistir, faça o teste de fumaça na oficina."))
        putAll(group(mapOf("P0500" to "Sinal do sensor de velocidade do veículo com falha."),
            "Sensor de velocidade, conector, fiação ou rede de comunicação.","Verifique o conector do sensor de velocidade.",DtcSeverity.INFO,
            "A velocidade do veículo é usada por várias funções, como painel, controle de marcha lenta e cálculo de consumo. A falha pode afetar o velocímetro e a marcha lenta.",
            "Inspecione o conector e o chicote do sensor.","Compare a velocidade lida com a velocidade real (GPS).","Troque o sensor se o sinal estiver ausente."))
        putAll(group(mapOf("P0505" to "Sistema de controle de marcha lenta com falha."),
            "Corpo da borboleta sujo, entrada de ar falsa ou válvula de marcha lenta.","Limpe o corpo da borboleta e procure entrada de ar falsa.",DtcSeverity.ATTENTION,
            "A ECU controla a marcha lenta pela borboleta ou por uma válvula própria. A falha causa marcha lenta alta, baixa ou instável e pode fazer o motor apagar ao parar.",
            "Limpe o corpo da borboleta.","Procure entrada de ar falsa.","Faça a readaptação da borboleta, se aplicável.","Verifique a válvula de marcha lenta, se o motor tiver uma."))
        putAll(group(mapOf("P0606" to "Falha interna do processador da central do motor (ECU)."),
            "Defeito da ECU, alimentação ou aterramento da central.","Confira alimentação, aterramentos e a tensão da bateria.",DtcSeverity.ATTENTION,
            "A ECU detectou erro em seu próprio processamento. Pode causar comportamentos imprevisíveis, modo de emergência ou falhas intermitentes.",
            "Verifique a bateria, os aterramentos e a alimentação da ECU.","Apague o código e verifique se retorna.","Se persistir, consulte uma oficina especializada; pode ser necessário reprogramar ou trocar a central."))
        putAll(group(mapOf("P0627" to "Circuito de controle da bomba de combustível aberto."),
            "Relé, fusível, bomba, fiação ou módulo de controle.","Verifique o fusível e o relé da bomba de combustível.",DtcSeverity.ATTENTION,
            "A ECU comanda a bomba de combustível. Com o circuito aberto, a bomba pode não funcionar, e o motor pode não pegar ou apagar.",
            "Confira o fusível e o relé da bomba.","Inspecione o conector e o chicote.","Meça alimentação e comando da bomba.","Troque a bomba apenas se a parte elétrica estiver correta."))
    }

}
