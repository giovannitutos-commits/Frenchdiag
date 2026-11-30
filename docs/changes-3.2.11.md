# FrenchDiag 3.2.11

- Pop-up de DTCs com os códigos detectados, exibido durante até 15 segundos no Painel e no Cluster, incluindo paisagem.
- Tocar no aviso abre a tela de falhas, com o botão de apagar e a confirmação existentes. Fechar o aviso não apaga códigos.
- A primeira consulta com códigos existentes também mostra o pop-up, sem emitir o som reservado aos novos códigos. Consultas repetidas não reiniciam o aviso. Um novo evento substitui o anterior e inicia seu próprio prazo.
- O botão de fechar dispensa o pop-up imediatamente. A troca entre Painel e Cluster não reinicia os 15 segundos do evento.

Validação automatizada registrada em validation-principal-3.2.11.json. Sem teste em veículo ou dispositivo físico. As falhas históricas de interface registradas na versão 3.2.4 não são consideradas resolvidas por esta alteração.
