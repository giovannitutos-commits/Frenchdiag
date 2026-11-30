# FrenchDiag 3.1.32 Teste Release

Pacote br.com.frenchdiag.teste, versão 3.1.32-teste-release, código 61. Mesma assinatura da 3.1.31; atualiza sem desinstalar e preserva os dados da versão de teste.

## Ícones

A causa era a geração de recursos: todos os arquivos launcher_X_d/l tinham o mesmo D verde, embora a seleção trocasse o alias corretamente. O gerador agora lê LauncherPalette.kt e grava a cor de cada paleta nos vetores normais, nos vetores com gradiente para API 24+ e nos recursos legados. F, conector e geometria preservados. Cada uma das 71 paletas tem pixels distintos, em fundo claro e escuro, comprovados por teste de renderização nativa. A prévia segue usando Drawable convertido em bitmap para aceitar adaptive-icon sem fechar a tela.

Ícones temáticos/monocromáticos do launcher do Android continuam sob controle do sistema; quando ativados, podem impor sua própria cor.

## Estilos e migração

O seletor oferece somente Clássico e Expressive. Preferências e layouts antigos HYPEROS ou GLASS migram para EXPRESSIVE, inclusive na validação de importação e backups, preservando parâmetros e demais ajustes. Componentes internos antigos que ainda são usados por outras funções não representam uma opção de estilo disponível.

## Dock Expressive

Superfície surfaceContainerHigh da paleta atual, tint de 82%, backdrop blur Haze de 20 dp e escala de entrada 0,5. O fundo amostrado é o conteúdo do próprio app, sem capturar a dock novamente. Ícones e texto ficam fora do desfoque. Fallback sem backdrop disponível usa superfície a 94% para legibilidade. Borda sutil, com reflexo branco de 1,5 pixel físico no trecho plano superior, alpha máximo 0,38 e gradiente suave até transparente. Margem inferior 16 dp adicional aos insets da navegação/teclado já tratados pelo app. Não duplica o padding de gestos. A dock Clássica continua sólida. Não foi criada uma opção Glass nem reintroduzido HyperOS.

## Física de movimento

Transições entre páginas e categorias Expressive usam deslocamento e escala curtos com spring (dampingRatio 0,8 e stiffness 400), sem o atraso inicial da navegação anterior. Diálogos abrem com escala de mola; botões Expressive conservam os componentes de morphing Material 3 já presentes. As leituras da ECU e posições do dedo não são interpoladas. O Clássico conserva a apresentação sem a mola das páginas Expressive.

## Feedback contextual

O modelo emite eventos sem replay somente após conexão Bluetooth real preparada e após resposta positiva da ECU ao apagamento de DTCs. Não há evento Bluetooth ao conectar por Wi-Fi. Recusa, cancelamento ou pré-condição inválida não emitem confirmação de apagamento.

O celular reproduz os eventos somente em primeiro plano e no estilo Expressive. Conexão: onda curta e suave; confirmação de apagamento: EFFECT_CLICK em Android compatível, com fallback curto nas versões antigas. Respeita a opção de vibração de toque do Android, ausência de vibrador e a opção própria em Aparência e dock (Feedback tátil de conexão e diagnóstico). Nenhum replay ao reabrir o app. Sensação física e controle de amplitude dependem do hardware; não houve avaliação em aparelho físico.

## Validação

38 testes selecionados aprovados, zero falhas/erros. Incluem renderização de todas as paletas, abertura de Aparência, dock com backdrop e controles clicáveis, migração HyperOS/Glass em layouts, importação/backups, configuração release e serviço Android Auto, opt-out de vibração e efeitos distintos. Testes de integração de apagamento usam adaptador/ECU simulados e verificam ausência de feedback de sucesso quando o motor está ligado, o veículo está em movimento ou a ECU recusa.

APK release compilado, assinatura conferida e igual à versão anterior; ZIP/DEX íntegros, sem classes duplicadas. Capturas em docs/validation-3.1.32-teste-release. A imagem expressive332-backdrop.png usa um fundo listrado de teste para conferir a sobreposição da dock; não representa uma nova tela do app.

A configuração experimental de Android Auto da 3.1.31 permanece. Esta atualização visual não alega resolver a rejeição Package DENIED do host. Não foram alterados cálculos de turbo/vácuo, avanço ou cadência de leitura CAN.

Compilar: JDK 17, SDK 35, Gradle 8.13, ./gradlew assembleRelease. Artefato app/build/outputs/apk/release/app-release.apk.
