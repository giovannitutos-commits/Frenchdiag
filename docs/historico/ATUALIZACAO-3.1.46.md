# FrenchDiag 3.1.46 — edição dos manômetros

## Acesso
Configurações > Personalizar manômetros > Editar visual, escala e elementos. Também pode abrir a edição de um instrumento pelo painel.

## Indicador
Nos mostradores circulares e na barra horizontal, as opções aparecem no início da edição: Ponteiro, Barra, Ambos e Nenhum. Os mostradores HUD, LEDs e coluna usam o controle de preenchimento próprio. A opção Exemplo simulado permite conferir o resultado mesmo sem veículo conectado.

## Escala
Defina mínimo e máximo. Escolha de 2 a 25 marcações principais, incluindo as extremidades. A distribuição automática gera, por exemplo, 0, 20, 40, 60, 80 e 100 para seis pontos entre 0 e 100.
Ative Definir o valor de cada ponto para digitar uma sequência própria, como 0, 10, 35, 60, 90 e 100. Os valores devem ser crescentes e ficar dentro dos limites. As posições são proporcionais ao valor real. Os valores acompanham a conversão da unidade escolhida no aplicativo.
Também é possível escolher de 0 a 10 traços menores entre as marcações. Nos estilos com segmentos, a barra aceita de 2 a 100 segmentos.

## Tema RS
Visual > RS · tema enviado. Utiliza os PNGs originais de fundo e ponteiro do themeDir.rar enviado, com aro, fundo e logo separados para permitir ocultação. Os valores, escala, preenchimento e movimento do ponteiro são desenhados pelo FrenchDiag e acompanham a telemetria.
Referência dos recursos recebidos: tema GTI MK7 Performance Pack, Chillout / Jille Berends, conforme properties.txt. O aplicativo não importa configurações arbitrárias de outros temas Torque.

## Elementos
A aba Elementos reúne controles para valor, título, unidade, ícone, mínimo/máximo, números, traços, trilho da barra, fundo, aro, logo RS, aviso sem leitura, limites inferiores e idade da leitura. As opções do mostrador circular só aparecem nos modelos que as usam.
A imagem pessoal colocada por trás passa a aparecer sobre o fundo do mostrador e sob a escala e o indicador, inclusive no tema RS. Na frente, ela é desenhada sobre o mostrador.

## Organização
Seções visíveis em uma grade: Visual, Escala, Elementos, Tamanhos, Cores, Imagem, Posição, Ícone e Mín/Máx. A prévia permanece acima dos controles; Aplicar fica sempre disponível na parte inferior.
Exportação .fdmeters preserva as novas opções. Arquivos da 3.1.45 continuam importáveis.

## Verificação
Build release e assinatura APK verificados. 23 testes passaram: persistência, modos independentes, pontos personalizados inválidos, compatibilidade, edição pela interface e renderização do tema. Conferidas imagens de renderização do editor e do mostrador RS em teste Android com gráficos nativos. Comunicação com ECU não foi alterada nem testada em veículo nesta versão.
