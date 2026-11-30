package br.com.frenchdiag.data

data class LinkDiagnosis(val stage:String,val evidence:String,val action:String)
fun connectionDiagnosis(s:DashboardState):LinkDiagnosis = when {
 s.connected && s.ecuLastValidAt>0->LinkDiagnosis("Central respondeu","Há telemetria válida da ECU. A atualização pode variar por parâmetro.","Se uma leitura não atualizar, confira a disponibilidade do parâmetro e os detalhes de qualidade da conexão.")
 s.connecting && !s.adapterReady->LinkDiagnosis("Bluetooth / Wi-Fi","A abertura do transporte ainda não foi confirmada.","Confira o scanner ligado, o pareamento/permissão Bluetooth ou a rede e o endereço Wi-Fi. Abra a configuração para revisar.")
 s.adapterReady && s.health.exchanges.any{it.usable}->LinkDiagnosis("Comunicação com a ECU","O adaptador retornou respostas utilizáveis; ainda não há leitura atual da central confirmada.","Confira a ignição, o perfil e o protocolo selecionados. Resposta do adaptador não comprova resposta da ECU.")
 s.adapterReady->LinkDiagnosis("Resposta do adaptador","O transporte abriu, mas as respostas válidas do adaptador ainda não foram confirmadas.","Confira alimentação e compatibilidade do scanner. Consulte o registro de comunicação antes de atribuir a falha à ECU.")
 else->LinkDiagnosis("Sem evidência suficiente","Não há uma conexão ativa com etapas confirmadas.","Conecte ou tente novamente. O erro exibido e o registro de comunicação ajudam a distinguir transporte, adaptador e central.")
}
