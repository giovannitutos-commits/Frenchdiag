# FrenchDiag 3.1.36 Teste Release

- Navegação Expressive segue a estrutura da referência: cinco destinos numa cápsula e Configurações num botão tonal separado de cantos arredondados. A dock continua sem borda.
- A opção Mostrar nomes na dock também controla a legenda de Configurações. Ela usa o nome completo quando há espaço e uma abreviação em telas estreitas, mantendo a descrição acessível completa. Os alvos permanecem com pelo menos 48dp no teste de largura de 320dp com margens.
- Ícones Material com estados de contorno/preenchido, seleção que desliza entre os destinos, escala discreta e transições de cor. As ações são disparadas imediatamente; a animação é apenas visual.
- A fonte do Haze no painel é a área de conteúdo. Dock real e prévia usam a mesma função de vidro, intensidade, blur de 32dp e tratamento de luz. O efeito depende do fundo: com cartões atrás fica evidente, sobre fundo liso fica discreto. O fallback de renderizadores sem suporte a blur permanece uma tinta translúcida.
- Abertura usa fundo e texto do tema, com desenhos do logo sem retângulo preto. Variações clara/escura da marca têm contraste apropriado; a janela da Activity escolhe o tema salvo e os recursos de splash nativo da API 31+ selecionam o desenho correspondente. O launcher e suas preferências não são alterados.

## Validação

Testes de interface com renderização nativa verificam rótulos ligados/desligados, Configurações fora da cápsula, deslocamento da seleção, alvos de toque e término único da abertura. Também são verificados temas de splash, statusbar, cores semânticas, idiomas, leituras sob demanda e importação de layouts. Evidências em `docs/validation-3.1.36-teste-release`.

As imagens são renderizações de teste, não capturas do celular. O desfoque real precisa ser conferido no renderizador do aparelho. Sem alterações no protocolo de ECU ou na aprovação/elegibilidade do Android Auto.
