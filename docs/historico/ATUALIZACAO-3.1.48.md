# FrenchDiag 3.1.48

## Pressão atmosférica e vácuo
Preserva a alteração da versão 3.1.47 recebida da outra conversa: na tela inicial, pressão relativa = pressão absoluta da ECU − pressão atmosférica. Mantém valores negativos para indicar vácuo, nas pressões de turbo medida/solicitada e de admissão/coletor.
Usa AtmosphPress/33 quando atual e válido; sem leitura válida usa 1013,25 mbar. A conversão para a unidade escolhida acontece após a compensação. As amostras originais da ECU ficam preservadas. Exemplo: atmosfera de 1000 mbar, pressão absoluta de 1500 mbar → 0,5 bar; pressão absoluta de 400 mbar → −0,6 bar.
Nos manômetros, o turbo já desconta a atmosfera; valores negativos são exibidos com Mostrar vácuo ativado. Quando disponível, essa opção usa o sensor do coletor para obter o vácuo real. Sensores de turbo antes da borboleta podem não medir o vácuo do coletor.

## Valor e unidade em posições independentes
Personalizar manômetros > Editar > Textos. Ajuste horizontal e vertical do valor e da unidade (rpm, °C, bar etc.) separadamente. As posições pertencem a cada instrumento e acompanham suas dimensões. Os botões permitem centralizar ou restaurar as posições do modelo.
Os ajustes funcionam também em texto, LCD, barras e estilos de jogo. O tamanho continua na aba Tamanhos.

## Manômetro personalizado
Visual > Personalizado · montar com imagens > Montar camadas com minhas imagens (ou aba Imagem).
Escolha arquivos do celular para Fundo, Ponteiro e Frente. A frente pode conter aro, vidro ou logo; PNG com transparência permite combinar os elementos. Cada camada tem posição, tamanho e opacidade independentes, além de troca/remoção de imagem.
No ponteiro, ajuste o eixo dentro da imagem, a posição desse eixo no mostrador, correção angular, início da escala e percurso. Por padrão a arte aponta para cima, com eixo no centro da borda inferior. Sem imagem do ponteiro, o app desenha um ponteiro simples.
Ordem: fundo → escala/barra → ponteiro → valor/unidade → frente. As opções anteriores de escala, cores e elementos permanecem disponíveis.

## Arquivos
A exportação .fdmeters inclui as imagens, posições dos textos e ajustes do ponteiro. Não depende dos arquivos permanecerem na galeria. Layouts anteriores recebem os padrões e continuam importáveis.
Imagens são reduzidas até 1024 px, preservando proporção e transparência, com limite de 1 MB por imagem após conversão em PNG.
