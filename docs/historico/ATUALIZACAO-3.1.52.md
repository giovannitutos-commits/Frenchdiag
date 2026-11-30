# FrenchDiag 3.1.52 — vácuo na tela inicial e escolha individual

Corrigida a diferença entre a tela inicial e o manômetro: Pressão do turbo agora usa a pressão válida e atual do coletor (IntakeAirPress/0B), quando disponível, com conversão de unidade e desconto da pressão atmosférica. Sem leitura válida do coletor, usa a leitura do turbo. Pressão de turbo solicitada continua usando o alvo da ECU, sem substituir pelo coletor.

Na configuração individual de parâmetros de pressão, a opção Mostrar vácuo permite ou bloqueia valores negativos. Desativada, a apresentação relativa é limitada a zero. A escolha é salva por parâmetro no painel, nos layouts exportados e nas configurações de orientação existentes. Layouts anteriores mantêm a opção ativada na tela inicial. Não altera a opção independente do manômetro.

A consulta ao coletor é priorizada quando Pressão do turbo estiver visível, mesmo que o coletor não esteja fixado no painel. Valores, barras e mínimos/máximos usam a fonte correspondente. Amostras originais da ECU não são modificadas.

Validação: APK release 3.1.52 (81) compilado e 24 testes direcionados aprovados, incluindo uso real de DensePanel, salvamento da chave pelo editor, fallback, unidades, leitura solicitada independente, prioridade de consulta, histórico e importação de layouts antigos.

Verificação adicional: dois testes legados de PanelOrientationTest esperam seleção e quantidade de colunas antigas. As falhas estão nas linhas 10 e 16; PanelOrientation.kt é byte a byte idêntico à base 3.1.51. Esse comportamento preexistente não foi alterado nesta atualização.
