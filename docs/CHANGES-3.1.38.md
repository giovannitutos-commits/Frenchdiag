# FrenchDiag 3.1.38 Teste Release

## Ícones

- Símbolos automotivos vetoriais para arrefecimento (termômetro/ondas), turbina (carcaça/rotor), óleo (lata de óleo), injeção (bico/jatos), ignição (vela), admissão (filtro), combustível, bateria, rotação/velocidade, câmbio e falhas. Seleção baseada na chave canônica e unidade, independente do idioma.
- A mesma seleção é usada nos parâmetros do painel, na lista de Motor e nos manômetros. Sem consultas extras à ECU.
- Editor individual do manômetro: aba Ícone, com Mostrar ícone, posição horizontal/vertical de 0 a 100% e tamanho de 60 a 200%. A prévia responde imediatamente. Ajustes persistem por slot, exportação de layout e backup; layouts anteriores recebem valores padrão.
- Overlay comum para todos os estilos, inclusive esportivo, clássico, texto e LCD. A posição é relativa ao mostrador, mantendo proporção ao redimensionar e trocar a orientação.

## Dock e Glass

- Substituída a entrada/saída com contêiner de AnimatedVisibility por translação e opacidade da camada inteira. A composição de alfa usa ModulateAlpha, evitando o recorte da sombra fora dos limites da camada.
- O botão de revelar e a dock ficam sobrepostos no mesmo alinhamento inferior; a entrada do botão não empurra a cápsula durante a saída.
- Desfoque Haze de 40dp, amostragem reduzida para controlar custo, menos tinta opaca e reflexo diagonal/luz de profundidade no interior. Sem borda adicionada. Gradientes de reflexão são armazenados em cache por tamanho.
- Mesma implementação e intensidade na dock real e na prévia. Fundo liso produz vidro mais discreto; há fallback translúcido para renderizadores sem desfoque.

## Degradê escuro

O degradê suave usa preto e alfa decrescente no modo escuro. No modo claro mantém os tokens de superfície claros.

## Validação

Testes de símbolos, posicionamento, ocultação, estilos, editor com prévia, exportação/backup, importação de arquivos antigos, animação em quadros intermediários, fontes da dock, cores dos cabeçalhos e idiomas. Evidências em `docs/validation-3.1.38-teste-release`.

Imagens de teste renderizadas localmente; Glass e transição precisam de conferência visual no aparelho real. Sem alterações nos protocolos de leitura ou na elegibilidade do Android Auto.
