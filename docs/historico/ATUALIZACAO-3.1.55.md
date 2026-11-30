# FrenchDiag 3.1.55 — Registros, Motor e força G

Registros reorganizados com controles de gravação recolhíveis, importação/exportação no topo, agrupamento por dia, ordenação, busca em nome/nota/arquivo e filtros por intervalo de datas, faixa diária de horário e origem (veículo, importado, simulado). Horários que atravessam meia-noite são aceitos. Os filtros selecionam arquivos, sem recortar o conteúdo dos CSV. A data preservada é a de criação/início nos registros nativos e a de importação nos arquivos importados, conforme o histórico anterior.

Cada sessão aceita nome e nota sobre as condições do teste. O nome é usado na listagem e no nome exportado, acompanhado do identificador original para evitar colisões. Internamente o identificador permanece estável, preservando a data, o arquivo em gravação, índices e o original importado. Notas ficam em um arquivo auxiliar; os dados CSV não são alterados.

O menu Exportar permite todos os CSV, resultados do filtro ou selecionados. O ZIP contém os CSV, notas-dos-registros.txt legível e registros.json com a identificação e datas. As cópias mantêm linhas completas, inclusive durante gravação; a compactação ocorre fora do bloqueio do gravador. O original importado continua disponível individualmente pelo menu da sessão.

Na tela Motor, adicionadas lista compacta, contagem de leituras atuais e atalhos para fixar/remover sensores no painel. A seleção anterior do painel é preservada. Busca e gráficos continuam disponíveis, sem iniciar rotinas de manutenção ou consultas novas ao clicar em fixar.

Novo parâmetro/estilo Força G, disponível sem conexão OBD. Usa os sensores do celular para o gráfico lateral/longitudinal, rastro, valor em g, pico e botão Zerar. A projeção leva em conta a gravidade e a rotação da tela. Sensores de aceleração linear/gravidade são preferidos; na ausência deles, usa acelerômetro com filtro, cuja estimativa pode variar em acelerações prolongadas. É necessário manter o telefone fixo e zerar parado. Sem sensor ou dado atual, mostra indisponibilidade, sem inventar zero.

A coleta do sensor é compartilhada e encerrada quando os medidores são removidos ou o aplicativo sai do primeiro plano. Prévia simulada não registra sensores. O manômetro G não consulta a ECU e não integra o CSV de parâmetros da ECU. Calibração e pico são locais à exibição e podem ser zerados; a configuração do manômetro é portátil nos layouts. Em aparelhos reais, disponibilidade e precisão dependem dos sensores/montagem do celular.

Validação: assembleRelease e 38 testes automatizados aprovados (registros, identificação/nota em tela cheia, filtros/exportação ZIP, Motor, sensores G simulados, cálculo/rotação, layouts e manômetros customizados). APK com assinatura verificada. Sem validação física dos sensores em veículo nesta execução.
