# FrenchDiag — principal 3.2.3

Pacote `br.com.frenchdiag`, versionCode 93, mesma assinatura. Instale por cima da principal sem desinstalar.

- Degradê suave da barra superior restaurado: o cabeçalho fica transparente sobre a pintura do degradê quando a opção está ativa. A opção de fundo sólido continua disponível; alterações do estilo de dock preservam a escolha do degradê. Mantidas as proteções de legibilidade de avisos e operações em andamento.
- Cor Original baseada nas barras Peugeot Sport da imagem fornecida: #C0DC0B, tom predominante da imagem JPEG. No escuro, é a cor primária; no claro, a mesma cor aparece nos contêineres e o texto primário usa tom derivado com contraste legível. As cores do Android, cores personalizadas e a paleta azul do modo noturno permanecem opcionais e preservadas.
- Configurações continua separada dos cinco destinos, com o mesmo efeito de fundo da dock, ícone de destaque, pressão animada discreta e rótulo curto Config. O nome acessível completo continua Configurações.
- Cabeçalho contextual: Painel mantém edição e gravação; Registros mostra contagem de CSVs e controle de gravação; Diagnóstico mostra contexto de falhas/centrais; Oficina mostra testes/manutenção. O lápis existe somente no Painel e não muda de aba. Ao sair do Painel, o modo de organização é encerrado.
- Gravação por toque longo em Registros, aviso por ponto vermelho e contador DTC da dock preservados.

Backup anterior: FrenchDiag-Backup-Principal-3.2.2.zip contém APK e projeto originais. Android pode bloquear downgrade direto; a restauração sem apagar dados exige recompilar o projeto anterior com versionCode superior e a mesma chave.

Validação em docs/validation-principal-3.2.3.json. Sem teste em aparelho/adaptador/veículo físico.

---

# FrenchDiag — principal 3.2.2

Pacote `br.com.frenchdiag`, versionCode 92, mesma assinatura. Atualize sem desinstalar.

- FrenchDiag destacado no cabeçalho; nome da tela, veículo/ECU e taxa de leitura continuam disponíveis abaixo.
- Fundo tonal contínuo entre a área dos ícones do Android e o cabeçalho, também ao rolar, evitando a faixa preta desconectada visualmente. O preto AMOLED do restante da tela e a opção de tela cheia são preservados.
- Gravação: somente ponto vermelho pulsante na dock e no cabeçalho, com descrição acessível. Sem texto REC ou pílula de cronômetro. Segurar Registros continua iniciando/parando a gravação; um toque continua navegando.

Backup anterior: FrenchDiag-Backup-Principal-3.2.1.zip. Validação em docs/validation-principal-3.2.2.json. Sem teste em aparelho ou veículo físico.

---

# FrenchDiag — principal 3.2.1

Atualização da principal 3.2.0, pacote `br.com.frenchdiag`, versionCode 91, mesma assinatura. Instale por cima sem desinstalar.

- Status de conexão: comparação de horários tolera a chegada de uma amostra entre o último tick visual e a recomposição. A cor, o ícone e o texto usam o mesmo estado; não há comando de reconexão disparado pela simples atualização visual. Se o adaptador continua conectado sem leitura recente, mostra Sem leitura; ao tocar, abre detalhes da conexão. Queda real continua oferecendo Reconectar.
- Barra flutuante de gravação removida do Painel, Motor e Registros.
- Segure Registros na dock para iniciar/pausar CSV, sem navegar. Um toque abre Registros. O selo REC pulsante sinaliza gravação ativa, e Diagnóstico recebe um contador de DTCs conhecidos. As mesmas ações valem para dock Expressive, clássica e navegação lateral. Um registro de comunicação ativo também mantém o aviso de gravação.
- Um toque no sensor do Painel entra/sai da tela cheia. Dois toques mantêm o editor individual; ali, Ver gráfico do sensor abre o gráfico, e voltar retorna ao mesmo editor sem descartar o rascunho. Arrastar para reordenar é preservado.
- Marcar evento permanece em Registros, no card de gravação, junto de Gravar/Pausar.
- Relatório para oficina usa o cabeçalho com seta Expressive. Rotinas, introdução e outros atalhos de retorno foram padronizados, eliminando os botões de texto duplicados de conexão.
- Introdução atualizada com os novos gestos.

Os selos de falhas mostram somente códigos já conhecidos nas consultas; ausência de selo antes de ler não significa ausência de falhas. O histórico ao vivo continua limitado às amostras retidas. Não foram adicionadas consultas OBD para animações ou avisos da dock.

Backup da 3.2.0 anterior: FrenchDiag-Backup-Principal-3.2.0.zip contém APK e projeto originais. O backup da 3.1.55 continua preservado. Android pode bloquear downgrade direto; para restaurar sem apagar dados, use o código anterior com versionCode superior e a mesma assinatura.

Validação automatizada: docs/validation-principal-3.2.1.json. Sem teste em aparelho/adaptador/veículo físico.

---

# FrenchDiag — versão principal 3.2.0

Atualização da principal 3.1.55, pacote `br.com.frenchdiag`, versionCode 90, mesma chave de assinatura. Instale por cima da principal anterior. Não desinstale para manter as preferências e os registros. As preferências do aplicativo de testes separado não são transferidas automaticamente.

## Navegação e uso

- Dock: Painel, Cluster, Diagnóstico, Oficina e Registros. Configurações permanece no botão separado.
- Painel: pílula Conectar reutiliza o adaptador salvo; Ativo abre detalhes reais da conexão. REC inicia/pausa a gravação, com contador quando existe sessão. Lápis abre a organização dos sensores e o reset de picos.
- Diagnóstico: seta de Ler/Apagar escolhe a central; apagar mantém a confirmação existente. O selo Kryptonite aparece somente após consulta concluída sem códigos e sem erro. Não certifica a saúde de todo o veículo.
- Sensor: um toque abre o gráfico com transição; dois toques mantêm a personalização individual. Arrastar mantém a organização. O gráfico ao vivo usa as amostras efetivamente retidas (até 600 por canal), sem inventar um histórico de cinco minutos.
- Registros: barra flutuante recolhível para gravar/pausar e marcar eventos. Os eventos também seguem nas exportações Excel e MegaLogViewer.
- Configurações: busca por palavra-chave, categorias e ajustes técnicos agrupados. Picture-in-Picture somente em Painel & Aparência. Feedback ao toque e vibração de novos picos em Alarmes & Shift Light; picos são opcionais e limitados em frequência.
- Voltar no Painel mantém Sair / Minimizar / Cancelar. Introdução atualizada para localizar as funções.

## Implementação e limites

Inclui as melhorias da série de testes 3.2.0, modo AMOLED automático, guias magnéticas e simulação nos manômetros, contorno periférico dos alarmes, TTS com atenuação, TPMS, gráficos de logs e gatilhos com pré-buffer; preserva as implementações e precondições existentes.

Componentes Expressive: Split Buttons, Floating Toolbar, grupos conectados, LoadingIndicator, progresso ondulado nos testes com duração conhecida, superfícies tonais, carrossel de módulos e selo MaterialShapes.Cookie12Sided. Roboto Flex incluída com licença OFL em assets/RobotoFlex-OFL.txt. Transições compartilhadas e retorno preditivo nos detalhes de sensores/falhas.

ABS e BSI permanecem indicados como indisponíveis no menu: não há perfil de protocolo implementado para inventar consultas a essas centrais. Os tempos 6/28s seguem os testes já temporizados; operações de duração desconhecida permanecem indeterminadas. Freeze frame depende do quadro realmente retornado/salvo pela ECU.

Backup independente: FrenchDiag-Backup-Principal-3.1.55.zip contém o APK e o projeto originais. Android pode bloquear downgrade direto; para restaurar mantendo os dados, recompile o código antigo com versionCode superior ao instalado e a mesma chave. O projeto/backup contém chave de continuidade: mantenha-o privado.

Validação automatizada documentada em docs/validation-principal-3.2.0.json. Não houve teste em celular, adaptador ou veículo físico nesta entrega.

---

## Histórico anterior

# FrenchDiag — versão principal 3.1.44

Extremos sem fundo. Veja `docs/CHANGES-3.1.44.md`.

# FrenchDiag — versão principal 3.1.43

Veja `docs/CHANGES-3.1.43.md`. Extremos arrastáveis na tela, integração das alterações da teste 3.1.42 e atualização do aplicativo principal. Compile `assembleRelease`; pacote `br.com.frenchdiag`.

# FrenchDiag — teste release 3.1.38

Ícones automotivos no painel e nos manômetros, posição/tamanho do símbolo ajustáveis na aba Ícone; animação da dock sem recorte, Glass refinado e degradê preto no modo escuro. Veja `docs/CHANGES-3.1.38.md`. Compile `assembleRelease`; pacote `br.com.frenchdiag.teste`.

# FrenchDiag — teste release 3.1.37

Correção do recorte nas legendas da dock e novo ícone Dashboard para Medidores. Veja `docs/CHANGES-3.1.37.md`. Compile `assembleRelease`; pacote de teste `br.com.frenchdiag.teste`.

# FrenchDiag — teste release 3.1.36

Veja `docs/CHANGES-3.1.36.md`: dock inspirada na referência com cápsula + ação de configurações separada, legendas nas seis ações, ícones com estados e seleção animada; abertura adaptada ao tema. Compile `assembleRelease`; pacote `br.com.frenchdiag.teste`.

# FrenchDiag — teste release 3.1.35

Veja `docs/CHANGES-3.1.35.md`: statusbar e degradê respeitam o tema claro, dock de vidro unificada sem borda, tipografia tabular, cores semânticas e interação Expressive. Compile `assembleRelease`; pacote `br.com.frenchdiag.teste`.

# FrenchDiag — teste release 3.1.34

Veja `docs/CHANGES-3.1.34.md`: dock sem borda, leitura da aba Motor sob demanda, novos layouts de Motor/Falhas e seis idiomas offline. Compile `assembleRelease`; pacote `br.com.frenchdiag.teste`, atualização da versão de teste anterior.

# FrenchDiag — teste release 3.1.33

Veja `ATUALIZACAO-3.1.33-TESTE-RELEASE.md`: aparência com prévia ao vivo, dock Expressive sólida/transparente e remoção dos controles de ícone e botões circulares. O redesenho geral permanece uma proposta para aprovação.

# FrenchDiag — teste release 3.1.32

Veja `ATUALIZACAO-3.1.32-TESTE-RELEASE.md` para cores dos ícones, estilos Clássico/Expressive, dock translúcida, animações e feedback contextual. Compile `assembleRelease`.

# FrenchDiag — teste release 3.1.31

Veja `ATUALIZACAO-3.1.31-TESTE-RELEASE.md`. Compile `assembleRelease` para esta experiência do Android Auto. O pacote continua `br.com.frenchdiag.teste`.

# FrenchDiag — projeto de teste 3.1.30

Veja `ATUALIZACAO-3.1.30-TESTE.md` para a correção de Aparência e dock. Compile `assembleDebug` para atualizar o pacote de teste existente.

# FrenchDiag — projeto de teste 3.1.29

Veja `ATUALIZACAO-3.1.29-TESTE.md` para alterações, limites, validação e instalação separada. Compile `assembleDebug` para o pacote de teste.

# FrenchDiag

Aplicativo Android de diagnóstico e monitoramento automotivo. Identificador: `br.com.frenchdiag`. Versão 3.1.28, código 57.

Inclui conexão OBD/PSA, parâmetros ao vivo, manômetros personalizáveis, estilo esportivo metálico, exibição de pressão relativa e vácuo, shiftlight, alarmes, registros e backup manual da personalização pelo seletor do Google Drive.

Consulte `ATUALIZACAO-3.1.28.md` para uso, escopo do backup e validação da entrega.

## Dock e alertas

Em Aparência e dock → Estilo do aplicativo, escolha Clássico, Expressive ou HyperOS. A seleção define o tema de todo o aplicativo: superfícies, cartões, diálogos, configurações, botões, cabeçalhos, menus, tipografia e navegação. Botões circulares e degradê suave do topo são opcionais. A opção Expressive mantém a navegação atual por padrão.

No alarme de cada parâmetro, escolha Mensagem de alerta ou Contorno no parâmetro. O contorno pode usar uma cor de alerta ou três cores por faixa, todas escolhidas pelo usuário. Configure o mínimo e máximo da faixa ideal e as cores abaixo/dentro/acima. Bip e vibração continuam usando o limite do aviso do alarme.

## Correção de avanço e turbo

A opção Correção de avanço unificada exibe o maior positivo quando houver; sem positivos, mostra o mais negativo. Todos zerados resultam em zero. Os manômetros de turbo descontam a pressão atmosférica automaticamente; Mostrar vácuo controla apenas a exibição dos valores negativos.

## Tela de instrumentos

Toque na tela de medidores e use o lápis para editar. Arraste o corpo para mover e o canto inferior direito para redimensionar. Use + para adicionar manômetros ou texto; a confirmação salva e a seta cancela. Até 24 instrumentos, com posições e dimensões separadas em retrato/paisagem. Os layouts e o backup incluem essa personalização.

## Compilação

Requisitos: JDK 17, Android SDK 35 e Gradle 8.13.

```sh
./gradlew assembleRelease testDebugUnitTest
```

O identificador atual cria uma instalação separada de versões que usavam outro pacote. O Android não transfere automaticamente os dados entre aplicativos com identificadores diferentes.

No estilo HyperOS, o fundo escuro é preto e os cartões usam cinzas neutros. Configurações usam título grande que se recolhe ao rolar, busca em cápsula e grupos arredondados com ícones coloridos. O padrão visual se estende às demais telas. A dock, seus ajustes e a seta de reabrir usam o backdrop do Haze, com ícones e textos desenhados sem blur. O antigo Glass é convertido automaticamente para HyperOS, inclusive em layouts e backups.

No HyperOS, as abas usam deslizamento horizontal com movimento de fundo reduzido; avançar e voltar nas categorias seguem sentidos opostos. Telas de edição em janela cheia usam animação de abertura/fechamento. A duração base é 380 ms e respeita a escala de animação do Android. Leituras ao vivo não disparam as transições.

## Leitura por tela e precisão

Painel/motor usam os parâmetros visíveis; manômetros usam somente os instrumentos configurados e suas dependências. A tela inativa não acrescenta suas consultas. Alarmes, Android Auto e viagens ativas conservam os sinais necessários. A gravação em CSV acompanha os consumidores da tela ativa, sem reativar o painel oculto. Parâmetros do mesmo bloco CAN continuam recebidos juntos. O RPM participa da fila equilibrada, em vez de ser repetido antes de cada outro bloco.

Turbo/vácuo usam uma casa decimal e correções de avanço usam números inteiros, tanto no valor quanto na escala. O cálculo e os dados brutos mantêm a precisão original.

Com Mostrar vácuo ativado no manômetro de turbo, a pressão real do coletor é usada quando disponível, tanto para vácuo quanto para pressão positiva. Somente o PID necessário é acrescentado à fila ativa. Quando essa leitura está válida, a consulta redundante do turbo é dispensada; a atmosfera mantém sua atualização periódica. Sem leitura válida do coletor, continua o comportamento anterior com o sensor selecionado e a referência atmosférica.
