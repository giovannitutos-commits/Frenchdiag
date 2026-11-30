package br.com.frenchdiag.data

data class SensorHelp(val measures:String,val interpretation:String)
fun sensorHelp(p:PsaParam):SensorHelp = when {
 p.label in setOf("Revs","0C")->SensorHelp("Velocidade de rotação do motor.","Sobe com a aceleração e varia com marcha e carga. Compare nas mesmas condições; uma oscilação isolada não identifica a causa.")
 p.label.contains("FuelPress") && p.unit in setOf("bar","mbar","kPa","MPa","Pa","psi")->SensorHelp("Pressão do combustível no circuito indicado pelo perfil. Solicitada é o alvo da ECU; medida é a leitura do sensor.","A demanda muda com carga e rotação. Compare solicitado e medido sem presumir que uma diferença isolada condena a bomba.")
 (p.label.contains("Turbo") || p.label.contains("IntakeAirPress") || p.label=="0B") && p.unit in setOf("bar","mbar","kPa","MPa","Pa","psi")->SensorHelp("Pressão de ar no ponto medido pela central. O turbo pode ser medido antes da borboleta; o coletor é outro ponto.","Varia com carga, borboleta e rotação. Diferencie pressão absoluta da relativa à atmosfera. No gráfico comparativo, os dois canais usam a referência original da ECU.")
 p.label.contains("Dephaser")->SensorHelp("Posição ou controle do comando de válvulas. O canal solicitado indica o alvo da central; o medido indica a posição observada.","O alvo muda com o funcionamento do motor. Compare as duas curvas; a unidade distingue ângulo de comando elétrico em porcentagem.")
 p.unit in setOf("°C","℃","°F")->SensorHelp("Temperatura no ponto indicado pelo nome do sensor.","Observe aquecimento e estabilização nas mesmas condições de uso. Água, óleo, ar e ECU têm comportamentos diferentes.")
 p.label in setOf("Battery","42") || p.unit=="V"->SensorHelp("Tensão elétrica informada pelo sensor ou pela central indicada.","Partida e gerenciamento de carga alteram a tensão. Compare motor desligado e funcionando; confirme uma suspeita por medição elétrica.")
 p.label.contains("Adv") || p.label.contains("Knock")->SensorHelp("Informação de ignição ou detonação indicada pelo canal do perfil.","Carga, combustível e temperatura influenciam a leitura. Correção e avanço são grandezas diferentes; não interprete um valor isolado como diagnóstico.")
 p.label.contains("O2") || p.label.contains("Mix")->SensorHelp("Informação da sonda de oxigênio ou correção de mistura indicada pelo canal.","Compare condições semelhantes e identifique a posição pré ou pós-catalisador. Tensão, corrente e correção percentual não são equivalentes.")
 else->SensorHelp(p.description.takeIf{it.isNotBlank() && it!=p.label} ?: "Sinal disponibilizado pela ECU, identificado pelo nome e unidade deste canal.","Observe a evolução junto de rotação, carga e temperatura. Sem documentação validada para esta ECU, não há uma faixa normal presumida.")
}
data class ComparisonPair(val requested:String,val measured:String,val name:String)
fun comparisonPair(key:String,available:List<PsaParam>):ComparisonPair? = listOf(
 ComparisonPair("TurboInstr","TurboPress","Turbo"),ComparisonPair("FuelPressInstr","FuelPress","Combustível"),
 ComparisonPair("InCamDephaserInstr","InCamDephaser","Comando de admissão"),ComparisonPair("ExCamDephaserInstr","ExCamDephaser","Comando de escape")
).firstOrNull{pair->key in listOf(pair.requested,pair.measured) && listOf(pair.requested,pair.measured).all{k->available.any{it.label==k && it.enums.isEmpty()}} && available.first{it.label==pair.requested}.unit==available.first{it.label==pair.measured}.unit}
