# FrenchDiag 3.1.28

Pacote br.com.frenchdiag, código 57. Mantida a assinatura das versões anteriores.

## Correção de vácuo

O manômetro de turbo usava apenas o sensor escolhido, que pode medir pressão antes da borboleta. Nesse caso ele pode permanecer próximo da pressão atmosférica mesmo com vácuo no coletor; com uma casa decimal, o mostrador permanece em 0,0.

Com Mostrar vácuo ativado, o manômetro agora prefere a pressão real do coletor quando houver um parâmetro compatível e uma amostra válida. A mesma origem é usada para vácuo e pressão positiva. A atmosfera é subtraída uma única vez; conversões de unidade, precisão interna, horário e qualidade da amostra são preservados. A pressão solicitada do coletor não é usada como leitura real.

A fila dos manômetros passa a incluir a dependência do coletor. Quando ela está respondendo, a consulta redundante do sensor de turbo é dispensada; a referência atmosférica continua sendo atualizada periodicamente. Apenas os blocos necessários ao instrumento permanecem ativos. Isso não reativa o painel principal.

Sem um sinal válido do coletor, mantém-se a leitura anterior do sensor selecionado. Valores ausentes, vencidos, futuros, negativos ou não finitos do coletor não são usados. O valor zero absoluto do coletor também é descartado. A referência atmosférica manual continua sendo usada quando não há atmosfera atual disponível.

A opção Mostrar vácuo é preservada nos manômetros e backups existentes. Desativada, mantém-se a leitura de turbo anterior, sem valores negativos. Turbo/vácuo continuam com uma casa decimal, e correção de avanço com números inteiros.

## Validação

Inclui o caso reproduzível de turbo a 1000 mbar, coletor a 380 mbar e atmosfera a 1000 mbar: o manômetro passa a mostrar -0,6 bar, mantendo -0,62 internamente. Testes de passagem por zero, pressão positiva, unidades, validade, backups e seleção de dependências.

Transporte serial simulado testa a consulta real do comando de coletor no perfil MED17.4.2, a retirada da consulta ao desativar o vácuo e sua retomada na mesma conexão. Os testes não medem o funcionamento com veículo, adaptador ou GPU físicos.

34 testes selecionados aprovados. APK release, assinatura de continuidade, alinhamento de 16 KiB e integridade DEX conferidos.
