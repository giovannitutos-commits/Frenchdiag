# FrenchDiag 3.1.50 — posição real dos textos do manômetro

Corrigido o ajuste horizontal do valor e da unidade de cada manômetro. Antes, o controle movia uma caixa larga e o valor permanecia alinhado à esquerda dentro dela; mesmo em 100%, um número curto podia continuar à esquerda do centro.

Agora a posição considera as dimensões reais do texto: 50% centraliza; 0% encosta à borda esquerda; 100% à borda direita. O ajuste vertical também usa a altura real do conteúdo. Valor e unidade continuam independentes. O botão Centralizar valor aplica 50% nos dois eixos.

O ajuste funciona também nos estilos texto, LCD e customizado. Mantidos os layouts existentes, as imagens customizadas, a seleção de central para DTCs e a pressão relativa/vácuo. Uma posição anteriormente compensada pode precisar ser recentralizada pelo botão.

Validação: APK release 3.1.50 (79) compilado e assinatura verificada; 23 testes aprovados, incluindo centro/bordas dos textos renderizados, independência entre valor/unidade, manômetros customizados, DTCs e pressão/vácuo. Imagem renderizada conferida.
