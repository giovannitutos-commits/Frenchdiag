# FrenchDiag 3.1.35 Teste Release

## Correções

- O degradê do cabeçalho agora usa superfícies do tema, em vez de preto fixo. Texto/ícones seguem o contraste do tema.
- Janelas de configurações pintam o fundo também sob os insets do sistema. Statusbar/navbar transparentes, sem scrim de contraste imposto; ícones claros/escuros definidos por janela. A prévia de aparência altera somente sua própria janela.
- Dock Expressive em uma única superfície arredondada, inclusive Configurações. Removido o FAB com elevação/captura de fundo independente que causava círculos sobrepostos. Alvos de toque de 48dp no layout de 320dp ou maior.
- Haze usa blur de 32dp, ruído discreto e luz difusa no interior da superfície, sem contorno. Calibração do controle reduz a tinta que escondia o fundo. Novo padrão 42%, faixa de intensidade 10–90%; valores salvos são preservados e recebem a nova calibração. Quando o renderizador não suporta o desfoque, o fallback é uma superfície tingida translúcida.

## Material Expressive

- Cards principais de Motor/diagnóstico e Atuadores com raios de 28dp e cantos assimétricos onde apropriado. Módulos têm forma responsiva ao pressionar, seleção destacada e expansão de tamanho por mola.
- Abas, abertura de telas e expansão dos gráficos usam molas com amortecimento 0,7 e rigidez 400. A animação não interpola amostras ou valores de sensores: leituras permanecem diretas.
- Valores do painel e medidores usam fonte tabular (`tnum`) e peso ExtraBold/Black. Valores da aba Motor têm destaque maior, com unidades leves. Tamanhos individuais e densidade do painel são preservados.
- Vermelho de diagnóstico independente das cores dinâmicas. Âmbar quente para aviso/registro e verde esmeralda para estados positivos; fundos escuros mantêm os containers, salvo preferência explícita AMOLED.
- Indicador Expressive durante operações na ECU e botões conectados para filtrar DTCs.

## Precisão dos filtros

Filtros: Todas, Ativas, Outras. Em consultas UDS 0x19, `testFailed` (bit 0) identifica ativo na leitura, `pendingDTC` (bit 2) identifica pendente e `confirmedDTC` (bit 3) identifica confirmado. Confirmado não é sinônimo de permanente. Bytes de status PSA 0x17 continuam não classificados, sem suposição de equivalência com UDS. Filtros se aplicam também às centrais secundárias usando o protocolo de cada perfil; ausência de status classificado não comprova ausência de falha. Os bytes e códigos originais continuam disponíveis.

## Validação

Evidências e resumo de testes ficam em `docs/validation-3.1.35-teste-release`. Testes de interface usam Robolectric com renderização nativa; fotos de um aparelho/central e validação com ECU real ainda são necessárias para confirmar o resultado em cada firmware. Nenhuma mudança de aprovação/elegibilidade do Android Auto.
