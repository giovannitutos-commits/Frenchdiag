# FrenchDiag 3.1.29 — versão de teste

Base: projeto 3.1.28. APK de teste: `br.com.frenchdiag.teste`, versão 3.1.29-teste, código 58, Android 6 ou superior. Instala ao lado da versão principal, com dados próprios. Para reutilizar o painel, exporte um layout na versão principal e importe na versão de teste após escolher a mesma ECU.

## Alterações

- Configurações reorganizadas em Meu carro e conexão; Cockpit e alertas de pista; Estilo e Material Expressive; Multimídia e backup. Pesquisa preservada. Detalhes técnicos de comunicação e gravação ficam sob modo avançado.
- Cards conectados com cantos 24/4 dp e borda discreta. Opção visual selecionada destacada com primaryContainer e maior altura. Navegação de 240 ms; mola 0,7/400 no destaque da dock e seleção do instrumento. Coordenadas de arraste e valores de telemetria continuam seguindo os dados diretamente.
- Tela de shiftlight reúne RPM, tamanho, posição por orientação, câmera, cores e sons. O RPM salvo nessa tela também atualiza o aviso dos medidores, preservando proporcionalmente as faixas de cores. Simulação local em janela cheia usa o recorte real informado pelo Android, somente em retrato. RPM simulado nunca entra nas leituras ou logs do carro.
- Sons PSA e demais sons inclusos tocam ao selecionar. Prévia anterior é cancelada ao escolher outro som.
- Ícone FD com prévia real, paleta recolhível e fundo Claro/Escuro/Sistema. As 71 variantes são cores do mesmo monograma; não são 71 desenhos diferentes. Seleção aplicada ao salvar. A escolha Sistema segue o tema do Android.
- Sensores do Android Auto independentes dos favoritos do celular, por perfil de ECU: escolher até seis, pesquisar e reordenar. Favoritos entram no layout exportado e backup; arquivos antigos continuam aceitos.
- Multimídia lê o estado mais recente sem fila de frames intermediários. Atualização comum limitada a uma chamada a cada 250 ms; conexão, marcha, códigos e alarmes podem antecipar a próxima atualização (verificação a cada 50 ms). O host continua controlando a taxa efetiva de renderização.
- Ícones automotivos normal/amarelo/vermelho conforme limites configurados e leituras recentes. Notificação curta ao entrar em alarme ou ao receber novos códigos. Não foram inventados limites universais de temperatura/pressão.
- Cabeçalho da grade com conexão e falhas; menu/paginação ocupam uma célula quando necessário para respeitar as duas ações permitidas pelo template. Em host com seis células, páginas com menu mostram até cinco sensores. Todos permanecem acessíveis.
- Reconexão pela tela de conexão. Apagamento exige confirmação, conexão real livre, RPM e velocidade recentes iguais a zero; falta de leitura ou movimento bloqueiam o botão. O modelo também verifica as pré-condições ao executar.
- Seletor Português/English/Sistema em Multimídia e backup, usando os catálogos offline existentes e traduções das novas entradas principais.
- Haze permanece nos elementos flutuantes existentes da dock; não foi acrescentado blur aos manômetros ou cards de configuração. Glass não foi reintroduzido.

## Adaptações e limites

A análise do Gemini citava redraws a cada 20–50 ms, mas o código original usava 1000 ms. A mudança aqui regula a apresentação da multimídia; não aumenta o tráfego CAN para simular velocidade de leitura.

Os status DTC PSA são bytes dependentes do protocolo/perfil. A lista conserva os códigos retornados e exibe o status bruto, sem chamar genericamente todos de ativos e sem ocultar códigos com uma interpretação não validada. A classificação universal ativo/inativo não foi implementada. A cor de falhas indica códigos retornados, não uma confirmação universal de DTC ativo.

Não foram alterados cálculo de boost/vácuo, avanço unificado nem protocolo de consultas CAN. A versão de teste tem configuração própria; a instalação não copia automaticamente os dados da principal.

## Validação

- APK debug compilado e assinado; verificação de assinatura aprovada.
- Integridade ZIP/DEX aprovada: zero classes duplicadas.
- 58 testes selecionados aprovados, zero falhas/erros. Incluem fluxo das novas configurações, favoritos/paginação, bloqueios de apagamento, layouts antigos e novos, seleção de ícone, turbo/vácuo, avanço unificado, consultas em lote, polling, geometria de câmera e faixas de RPM.
- Capturas reais de renderização Robolectric/Android conferidas em `docs/validation-3.1.29-teste`.
- Não equivale à execução de toda a suíte histórica de snapshots de interfaces antigas. Não houve teste físico com ELM327, veículo ou host Android Auto. Instalação/projeção no Android Auto continua dependente das permissões e suporte do host, como na versão base.

## Compilar

Use JDK 17, Android SDK 35 e Gradle 8.13. Execute `./gradlew assembleDebug`. O workflow incluído gera o APK de teste e executa as mesmas suítes selecionadas. O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

Referência de limites do template: https://developer.android.com/reference/androidx/car/app/model/GridTemplate.Builder
