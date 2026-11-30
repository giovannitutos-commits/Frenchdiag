# FrenchDiag 3.1.54 — gravação de todos os parâmetros

Nova opção Gravar todos os parâmetros na aba Registros e nas preferências de gravação. Desativada por padrão. A escolha persiste e só amplia as consultas enquanto a gravação CSV estiver ativa. Alterar o escopo encerra o arquivo atual; a próxima amostra abre uma nova sessão.

O modo completo grava os parâmetros cadastrados no perfil da ECU ativa, inclusive fora da tela e do manômetro, preservando a amostra original e seus horários. Parâmetros ainda não lidos ficam sem valor e com qualidade unavailable; amostras antigas continuam antigas/stale. Não inventa leituras novas. Para OBD-II genérico, a comunicação continua consultando somente PIDs suportados. Câmbio, direção e TPMS da conexão principal continuam com suas opções próprias; não são habilitados automaticamente como centrais secundárias.

As telas visíveis continuam compondo a fila prioritária. O modo completo habilita a fila de fundo já existente: em regime normal, três posições de primeiro plano para uma de fundo, quando ambos têm comandos elegíveis. Grupos CAN são consultados uma vez para os vários parâmetros da mesma resposta. A identificação do seletor automático também pode ser consultada no modo completo; falhas continuam sujeitas ao recuo existente.

## Impacto nas leituras

Consultar dados extras ocupa a mesma conexão serial. Portanto não há garantia de ausência de delay: depende da ECU, adaptador, duração das respostas, falhas e agrupamento CAN. A prioridade por posições da fila não garante uma proporção fixa do tempo quando uma resposta de fundo é lenta. Parar a gravação retorna à política normal da tela, mesmo mantendo a preferência de escopo completo ativada.

A validação inclui simulação do escalonador real e medição de escrita de CSV no ambiente de teste. Simulação e filesystem do computador não são medições do veículo nem do armazenamento do celular. Os resultados medidos são acrescentados após a execução dos testes.

## Indicador de gravação

Enquanto a gravação CSV ou o log de comunicação estiver ativado, o ícone Registros mostra um ponto vermelho pulsante, inclusive quando outra aba estiver selecionada. Funciona nas docks Expressive/clássica e na navegação lateral. Ao desativar ambos, o indicador e sua animação são removidos. Apenas a camada do ponto anima; não cria consultas à ECU nem muda a fila de leitura. O log bruto de comunicação continua sendo uma opção independente do CSV, mas também acende o mesmo indicador.

## Resultados da validação

APK release 3.1.54 (83) compilado; 29 testes aprovados, incluindo configurações normais sem modo avançado, preferência persistida, parâmetros ocultos, dados indisponíveis/stale, prioridade, recuo de falhas, CSV e animação renderizada do indicador nas navegações. A geometria do ícone permanece fixa durante a pulsação.

Simulação serial sem agrupamento, com uma leitura visível e duas ocultas:

| Cenário | Intervalo médio da leitura visível | Maior intervalo |
| --- | ---: | ---: |
| Modo normal, consulta de 50 ms | 50 ms | 50 ms |
| Completo, todas as consultas de 50 ms | 66,66 ms | 100 ms |
| Completo, consulta visível de 50 ms e oculta de 200 ms | 116,62 ms | 250 ms |

Com a mesma duração de cada consulta, o intervalo médio aumentou aproximadamente 33%. Respostas ocultas lentas podem causar um aumento maior. Consultas CAN agrupadas podem reduzir o custo adicional; esta simulação não mede uma ECU real.

Benchmark local de 50 escritas por cenário, após aquecimento: CSV com 8 parâmetros levou em média 0,102 ms/lote; com os 62 parâmetros da MED17_4_2, 0,321 ms/lote. É o filesystem do ambiente de teste, não o armazenamento de um celular. A principal limitação representada na simulação é a ocupação da conexão serial, não a escrita do CSV. Não houve medição em veículo real.

Arquivos brutos dos resultados em validation/recording354-latency.json e validation/recording354-write.json.
