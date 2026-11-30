# FrenchDiag 3.1.40 — Teste Expressive

Base: 3.1.39, mantendo a dock Haze Glass.
Referência: Compose-Material-3-Expressive-Catalog-main.zip fornecido pelo usuário.

## Implementado
- Formas animadas nos chips de seleção, botões de voltar/cabeçalho, indicador da dock e cadeado do tamanho individual.
- Listas das configurações com agrupamento por posição, cantos reativos ao toque e menos contornos no estilo Expressive.
- Sliders com trilha mais larga e ícones nas extremidades; ícones são ocultados quando não há espaço ao lado do cursor. Gestos e semântica nativos mantidos.
- Barra de ferramentas dos gráficos expansível: horizontal no celular e vertical em áreas largas. Pausar/retomar continua disponível quando recolhida.
- Indicadores de rolagem nas configurações, editores e listas de parâmetros/centrais. São visuais, não arrastáveis. Alturas variáveis em LazyColumn usam estimativa.
- Dicas por toque prolongado em voltar, navegação oculta, ícones da dock sem nomes, cadeado e ferramentas dos gráficos.
- Animações compartilhadas com MotionScheme.expressive; nenhum valor de telemetria foi interpolado.

## Compatibilidade
Os exemplos foram adaptados à versão Compose já usada pelo aplicativo. As APIs ainda indisponíveis do catálogo foram implementadas com componentes compatíveis, sem atualizar toda a base para versões alpha mais novas.
Os estilos Clássico e HyperOS usam os controles estáticos habituais. Nenhuma leitura, fórmula ou consulta OBD foi alterada.
