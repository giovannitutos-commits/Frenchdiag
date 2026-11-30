# FrenchDiag 3.1.51 — barra sólida e espessura

As barras dos manômetros circulares e lineares mostram somente a parte preenchida, com cor sólida. Não há trilho transparente na parte vazia, inclusive nos layouts já salvos com a antiga opção de trilho ativada. Sem leitura, a barra não é desenhada; a escala, números, moldura e indicação de ausência de leitura continuam configuráveis.

O ajuste Espessura da barra aparece logo abaixo da escolha do indicador quando a barra estiver ativa. Varia de 50% a 300%, com prévia imediata, e usa a espessura do indicador salva individualmente no manômetro e no arquivo de layout. Nos indicadores combinados, essa espessura também se aplica ao ponteiro. As barras dos estilos HUD, LEDs e vertical também ocultam os blocos vazios e respeitam a espessura.

Mantidos os ajustes de posição do valor e unidade da 3.1.50, os manômetros customizados, o diagnóstico por central e a pressão relativa/vácuo.

Validação: APK release 3.1.51 (80) compilado; 13 testes aprovados. Verificação de pixels confirma ausência do trilho nos estilos circular, esportivo, segmentado e linear, preenchimento opaco e alteração de espessura. Testado também o salvamento no editor/exportação e a posição dos textos.
