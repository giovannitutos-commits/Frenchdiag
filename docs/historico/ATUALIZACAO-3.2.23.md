# FrenchDiag 3.2.23 — Expressive padrão e atalhos personalizáveis

Versão principal, br.com.frenchdiag, código 113, sem ativação por chave. A edição licenciada continua separada e não foi alterada nesta atualização.

## Dock Expressive
O novo visual inspirado no Fotos substitui a antiga dock Expressive, mantendo o nome **Expressive** no seletor. Os estilos visíveis agora são Clássico, Expressive e ColorOS. O identificador PHOTOS permanece interno para compatibilidade com a versão 3.2.22. As preferências antigas EXPRESSIVE/GLASS/HYPEROS passam para o novo visual.

A atualização seleciona Expressive como padrão uma única vez e preserva cor, opacidade e transparência. Depois disso, escolhas posteriores são mantidas. O fundo utiliza os mesmos parâmetros Glass.Clear, tint, transparência e fallback da dock Expressive anterior, incluindo a resposta ao controle de opacidade. O modo de desempenho reduzido continua usando fundo sólido.

## Atalhos
Em Aparência e dock, escolha de dois a cinco destinos e altere a ordem pelas setas. Configurações permanece no botão circular separado. Destinos removidos da barra continuam disponíveis em Mais, incluindo Painel e Diagnóstico. O destaque de falhas conhecidas é encaminhado para Mais quando Diagnóstico está oculto; o menu mantém os indicadores específicos de cada destino. A restauração padrão recupera os cinco atalhos originais sem alterar o restante da aparência.

A ordem é armazenada em appAppearance/dockDestinations, incluída em exportação/restauração de aparência. Valores duplicados e índices inválidos são filtrados; configurações com menos de dois destinos válidos voltam aos cinco padrões.

## Prévia nas configurações
A prévia usa a própria dock real, o mesmo backdrop Vitro e os ajustes de tema, cor, opacidade, nomes, ordem e visibilidade. É possível tocar em destinos e em Mais para conferir os estados antes de aplicar. Alterar a ordem reinicia a seleção de demonstração no primeiro destino escolhido.

Os comandos de gravação real são desativados dentro da prévia. A edição só é salva ao tocar em Aplicar personalização; Cancelar descarta as alterações. A prévia não captura o fundo quando o modo reduzido ou a dock sólida estão ativos.

Confira VALIDACAO-3.2.23.txt para os testes selecionados. Vidro, fluidez e interação no aparelho físico ainda precisam de avaliação real.
