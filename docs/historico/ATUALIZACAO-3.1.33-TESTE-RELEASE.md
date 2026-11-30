# FrenchDiag 3.1.33 Teste Release

Pacote br.com.frenchdiag.teste, código 62, versão 3.1.33-teste-release. Mesma assinatura das versões de teste anteriores; atualiza sem desinstalar.

## Ajustes solicitados e concluídos

- Removida toda a personalização do ícone, incluindo paletas, seletor de fundo e prévia do ícone. O launcher usa novamente somente o monograma FD original, com fundo acompanhando o tema salvo do app. Preferências antigas de cor deixam de influenciar o alias. Os aliases antigos continuam declarados para permitir migração segura e desativação de componentes antes personalizados, mantendo um único ícone de inicialização.
- Removida a opção Botões circulares. Preferências e layouts antigos com circularHeader=true são normalizados para false.
- Clássico e Expressive continuam sendo os dois únicos estilos. Importações HyperOS/Glass continuam migrando para Expressive.
- No Expressive, nova opção Dock com transparência. Desligada: superfície sólida da paleta e sem captura de backdrop. Ligada: desfoque do conteúdo, reflexo superior e opacidade ajustável entre 25% e 85%, com padrão de 72%. A escolha é persistida e faz parte de layouts e backups. Clássico continua sólido.
- Prévia ao vivo acompanha tema, cor de destaque, estilo, nomes da dock, transparência, opacidade e exemplo do cabeçalho. A prévia de dock usa a implementação real, sobre cartões explicitamente ilustrativos dentro da mesma janela, em vez de simular o efeito com uma dock opaca. A antiga falsa prévia de navegação dentro do cartão de tema foi removida.
- Alterações de aparência são mantidas em rascunho até Aplicar personalização. Cancelar descarta o rascunho. Sem edição das leituras do veículo. Ao desativar transparência, o controle de opacidade é oculto, mas o valor fica guardado para reativação.
- A opacidade de fallback agora acompanha o valor escolhido, em vez de aplicar uma superfície a 94% na ausência de backdrop. Em fundo uniforme, transparência pode naturalmente parecer uma cor plana; a prévia ilustrativa permite verificar o comportamento sobre conteúdo.

## Validação

31 testes selecionados aprovados, zero falhas/erros. Incluem ausência dos controles removidos, prévia de tema claro sem salvar, alternância transparente/sólida antes de aplicar e persistência ao aplicar, diferenças efetivas nos pixels renderizados entre 25% e 85%, migração para o ícone original após mudança de configuração, único launcher ativo, migração de layouts antigos e round-trip de dock sólida/opacidade. APK release assinado, íntegro e sem classes duplicadas.

As capturas são de renderização nativa Robolectric; os cartões com RPM/água/turbo nas prévias são exemplos, não dados do carro. O resultado do launcher específico do aparelho e a sensação física dos hápticos não foram testados em hardware físico.

## Proposta de revisão pendente

A proposta visual apresentada na conversa para Painel, Falhas, Configurações e Aparência é um mockup para aprovação. Esta versão implementa somente as correções e controles explicitamente solicitados; não aplica ainda o redesenho geral das outras telas. As quantidades de colunas e personalizações dos parâmetros permanecem preservadas.

A configuração experimental de Android Auto da versão anterior é mantida; esta versão não alega resolver a rejeição Package DENIED. Cálculos de turbo/vácuo e ritmo de consultas CAN não foram alterados.

Compilar: JDK 17, SDK 35, Gradle 8.13, ./gradlew assembleRelease.
