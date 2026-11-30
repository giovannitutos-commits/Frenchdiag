# FrenchDiag 3.1.47 — pressão relativa na tela inicial

A tela inicial desconta a pressão atmosférica da pressão de turbo (medida e solicitada) e da pressão de admissão/coletor. Valores negativos são mantidos para mostrar vácuo. O sensor de turbo pode ficar antes da borboleta: nesse caso, consulte a pressão de admissão para visualizar o vácuo real do coletor.

Usa AtmosphPress/33 quando atual e válido, ou referência de 1013,25 mbar quando indisponível. A referência é consultada no painel ativo, aproximadamente uma vez por segundo. A unidade escolhida pelo usuário é aplicada após a compensação. Valores originais da ECU são preservados. Barras e mínimos/máximos do painel usam pressão relativa; extremos são compensados pela referência atmosférica atual.

Exemplo com atmosfera de 1000 mbar: 1500 mbar absolutos → 0,5 bar; 400 mbar absolutos → −0,6 bar.

Adicionado teste de regressão para pressão positiva, zero, vácuo, desconexão, ausência de leitura e referência alternativa. Compilação e testes não executados: o ambiente não contém o Gradle/SDK Android e o download do Gradle foi bloqueado por indisponibilidade de rede. APK ainda não gerado. Comunicação em veículo não validada.
