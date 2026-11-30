# FrenchDiag 3.2.19 — projeto para revisão, sem APK

Esta etapa implementa as funções aprovadas no projeto. Não foi executada montagem/empacotamento de APK. O APK anterior 3.2.18 permanece separado.

## Sensores e comparação

O gráfico de cada sensor inclui explicação do que mede, unidade original e interpretação geral das variações. Não são inventadas faixas de referência: limites de visualização ou de alarmes do usuário não são classificados como faixa normal de fábrica.

Para turbo, combustível e comando de válvulas de admissão/escape, a opção Comparar solicitado × medido só aparece se ambos os canais numéricos estiverem disponíveis e tiverem a mesma unidade. A comparação usa uma escala vertical comum, legenda e janela temporal compartilhadas, com lacunas preservadas. Pressões usam a referência original da ECU, sem tentar subtrair uma atmosfera atual de dados históricos. Ao abrir os detalhes, ambos os canais são incluídos na seleção de gráfico; nenhum canal é simulado se faltar amostra. Histórico limitado às amostras que o app já armazena.

## Conexão e últimas leituras

A folha de conexão distingue abertura do transporte Bluetooth/Wi-Fi, respostas do adaptador e telemetria da ECU de acordo com etapas realmente confirmadas. As orientações indicam verificações possíveis e mantêm o erro/registro original, sem atribuir causa física sem evidência.

Ao desconectar, uma cópia das últimas leituras válidas formatadas permanece nos cards do Painel, identificada com data e hora e a indicação desconectado. É uma cópia exclusiva para exibição, associada ao perfil: dados ativos são limpos e não alimentam alarmes, gravações ou diagnóstico. A cópia do Painel dura durante o processo do app; o widget possui sua própria cópia persistida. Ao mudar o perfil, valores de outro perfil não são apresentados como seus. Durante uma nova tentativa de conexão, os cards aguardam novas leituras.

## Desempenho visual

Em Configurações, o interruptor Desempenho visual reduz movimentos de navegação/controles e substitui o desfoque dos cards e da dock por superfícies simples. A escolha é persistida. Não muda o agendamento OBD, a gravação, o comportamento dos valores nem os alarmes. Animações de aviso e alguns efeitos menores podem permanecer.

## Restaurar parte do layout

No editor do Painel: restaurar ordem, tamanhos ou aparência. No editor do Cluster, no menu de layout: restaurar posições (inclusive mínimo/máximo), tamanhos ou aparência. A seleção de instrumentos, unidades e alarmes é preservada; no Cluster, somente a orientação atual é editada. Os comandos atuam no rascunho; é preciso Salvar. No Cluster, Desfazer também reverte a restauração parcial.

## Widgets Android

- Compacto (2 × 2): veículo, estado na atualização, horário e abrir o FrenchDiag.
- Monitor (4 × 2): até três parâmetros configuráveis por instância, CSV e última atualização.
- Resumo (4 × 3): última sessão salva, DTCs com data da consulta, quantidade de alertas no histórico do perfil e atalhos Painel/Diagnóstico/Registros.

A cor de destaque segue a seleção de aparência com ajuste para contraste em fundo escuro. O tamanho real em células depende do launcher. Os widgets são redimensionáveis e reconfiguráveis. Para selecionar parâmetros, abra o app com o perfil/leituras desejados e reconfigure o widget.

Os widgets não conectam ao adaptador e não geram consultas à ECU. Reutilizam instantâneos da sessão, com atualização limitada a uma vez a cada três segundos enquanto o processo está ativo e houver widgets adicionados. Sem o processo ativo, o conteúdo pode permanecer antigo: a interface diz explicitamente "na atualização" e mostra a data. Uma consulta DTC ainda não realizada é diferente de zero DTCs; códigos guardados não são transferidos a outro perfil.

## Validação

Compilação Kotlin/recursos e testes automatizados selecionados. Resultados em docs/validation-3.2.19/. Não houve teste em veículo, adaptador ou launcher físico. O APK continua pendente a pedido do usuário.
