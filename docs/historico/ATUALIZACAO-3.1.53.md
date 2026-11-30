# FrenchDiag 3.1.53 — RS e pressões solicitadas

O estilo RS · tema enviado foi renomeado para RS, mantendo o identificador torque_rs dos layouts antigos. O ponteiro RS foi redesenhado no renderizador: uma única peça contínua, com ponta na escala e base na borda circular da região central. Gira com a leitura e preserva o centro livre. A espessura continua ajustável.

A admissão solicitada (IntakeAirPressInstr) passa a descontar a pressão atmosférica no painel e no manômetro. A opção de vácuo permite valores negativos; desativada, o valor relativo é limitado a zero.

Com vácuo ativado, TurboInstr usa a admissão solicitada quando ela estiver disponível e atual, convertida para a unidade do parâmetro. Não usa a admissão medida para inventar uma solicitação. Sem admissão solicitada válida, mantém TurboInstr como origem; nesse caso, um alvo próximo da atmosfera pode continuar em aproximadamente −0,1 bar, conforme informado pela ECU.

A consulta da admissão solicitada é priorizada quando TurboInstr estiver visível com vácuo ativado. Mínimos e máximos acompanham a mesma origem. Leituras originais da ECU, gráficos brutos e gravações não são alterados.

Validação: APK release 3.1.53 (82) compilado, assinatura verificada e 31 testes aprovados. Inclui rotação/continuidade do ponteiro RS em três ângulos, imagem renderizada conferida, identidade do estilo RS, pressões solicitadas usando o catálogo MED17_4_2 real, fallback, prioridade de consulta, histórico, vácuo na tela inicial, barras e layouts. Nenhum comando foi enviado a um veículo real durante a validação.
