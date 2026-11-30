# FrenchDiag 3.2.0 — Teste 5

Base: projeto principal 3.1.55. Esta edição não usa Vitro e não substitui a instalação principal.
Aplicativo: FrenchDiag Teste. Identificador: br.com.frenchdiag.organizacaoteste.

## Navegação

- Painel: parâmetros ao vivo.
- Manômetros: instrumentos e imagens do painel; acesso direto na dock.
- Diagnóstico: falhas, centrais, pneus e acesso a Motor e leituras.
- Oficina: relatórios, rotinas, atuadores e terminal.
- Registros: viagens, sessões, filtros, identificação, notas, exportação e análise.
- Ajustes: busca fixa e sete categorias. Conexão & Adaptador; Veículo & Centrais; Painel & Aparência; Alarmes & Shift Light; Gravação & Viagens; Android Auto; Avançado & Backup.

As configurações, relatórios, operações, importações, backups, alarmes, parâmetros e callbacks anteriores continuam disponíveis. Os ajustes técnicos de gravação ficam somente em Gravação & Viagens → Ajustes técnicos de gravação.

## Novos recursos de teste

**Voltar:** na tela principal, pergunta Sair / Minimizar / Cancelar. Minimizar mantém a sessão em segundo plano. Sair encerra a gravação, solicita o encerramento da conexão e remove a tarefa. Durante um procedimento, mantém a lógica existente de encerramento do teste. Nas telas internas, retorna à navegação anterior; Motor retorna a Diagnóstico, e os manômetros ao destino de origem.

**Noturno/AMOLED:** desligado, sempre, horário configurável ou sensor de luminosidade. Fundo preto, contornos sutis e cores atenuadas; não altera o brilho salvo do aparelho. Sensor com estabilização de três segundos e margem de histerese. Sem sensor, usa o horário. A configuração fica em Painel & Aparência → Modo noturno / AMOLED automático.

**Editor dos manômetros:** grid magnético configurável para movimento, alinhamento de bordas/centros e guias visuais. No modo Editar, Simular valores anima os valores e permite conferir alarmes visuais. A demonstração pertence apenas à prévia; não publica leituras no modelo, não envia comandos e não grava dados simulados na sessão real. Salvar ou cancelar a edição encerra a simulação.

**Alarmes:** contorno periférico adicional. Âmbar no limite, vermelho pulsante além da margem de histerese/5% do limite. Conserva os alarmes individuais. Voz opcional em português com solicitação de foco transitório para atenuar música, sem alterar o volume permanentemente. Funciona na sessão em segundo plano; depende do TTS instalado e do comportamento do outro aplicativo de áudio.

**Análise de sessões:** na análise de um CSV, comparar até quatro canais, cada um com escala e unidade próprias. Pinça para ampliar, arraste para navegar e Detalhar intervalo para recarregar a região. Examina a sessão completa e limita a visualização a até 3.000 pontos por canal, mantendo extremos e lacunas inválidas. Exportação ampla por instante em CSV Excel (UTF-8 BOM, ponto e vírgula, decimal com vírgula) ou CSV MegaLogViewer (vírgula, decimal com ponto). Campos ausentes ficam vazios; não inventa leituras nem interpola. O CSV original e a exportação de todos os registros em ZIP continuam disponíveis.

**Picture-in-Picture (PiP):** escolha duas ou três leituras e abra Picture-in-Picture. Requer Android 8 ou posterior e suporte/autorização do aparelho. Usa a conexão existente e o cálculo de pressão relativa/vácuo do painel. Dados ausentes ou vencidos mostram —.

**TPMS:** silhueta superior do carro com pressão em psi e temperatura por roda. Destaca queda de pressão configurável em até 30 segundos de observações. A primeira leitura isolada não dispara alerta. Só acompanha os sensores enquanto a tela de pneus está aberta; não acrescenta consultas permanentes à sessão normal.

**Gravação automática:** armar por pedal, turbo relativo, correção de ignição negativa ou qualquer condição. Buffer circular de até cinco segundos anteriores, limitado em memória, com horários e qualidade originais. Duração posterior e duração máxima configuráveis. Ao atingir a duração máxima com condição ainda ativa, aguarda a condição cessar antes de novo disparo. Usa somente parâmetros disponibilizados pelo perfil e leituras atuais; não substitui correção de ignição por avanço genérico. Parar uma gravação automática desarma o gatilho.

**Terminal:** comandos AT, consultas UDS/payloads pelo transporte existente e monitor passivo ATMA limitado a três segundos. Histórico limitado e exportável. A mesma fila serializa leitura e comandos. Monitoramento interrompe temporariamente as consultas e recupera o prompt antes de continuar. Comandos que alteram estado exigem confirmação e verificações existentes de veículo parado/motor desligado; desconectam após a resposta para restaurar o perfil ao reconectar. Os filtros/cabeçalhos atuais limitam o que o monitor vê; não é captura irrestrita de toda a rede CAN.

## Validação

Compilação release e testes automatizados selecionados (contagem em validacao-teste320.json): lógica dos novos recursos, navegação, busca e categorias, escolha de saída, controle de gravação, filtros/exportação de registros, armazenamento de sessões e cálculo de turbo/vácuo. Conferência visual com renderização nativa Android simulada da tela de ajustes e da janela de saída. Assinatura e integridade do APK verificadas durante a entrega.

Não foi feito ensaio em veículo, adaptador físico ou telefone real nesta entrega. Latência de comunicação, disponibilidade dos PIDs, TTS com música e suporte PiP precisam ser conferidos no aparelho. O buffer em memória não cria uma conexão paralela; gravar todos os parâmetros e manter canais adicionais de gatilho aumenta a quantidade de consultas e pode alterar a cadência conforme adaptador/perfil. O terminal pausa consultas por projeto durante a operação.

A instalação de teste tem preferências e registros próprios. Use os mecanismos de exportação/importação existentes para transferir layouts ou arquivos desejados. As novas preferências experimentais são locais desta instalação e não alteram o formato dos backups antigos.

## Construção

JDK 17, Android SDK 35 e Gradle 8.13. `./gradlew :app:assembleRelease` (ou gradlew.bat no Windows). A configuração existente utiliza signing/preview.keystore para assinatura de teste. Não reutilizar essa chave pública de teste para distribuição comercial.

## Revisão de uso

Busca separada do conteúdo por 12 dp. Cards segmentados mais compactos, com altura mínima de 72 dp e crescimento conforme o texto. Busca, Voltar e salvamento permanecem acessíveis enquanto o conteúdo rola. Título visível também no estilo HyperOS.

O card de conexão é informativo; a configuração fica em Conexão & Adaptador. Backup/layout tem um único destino na lista de configurações: Avançado & Backup. Rastreamento de comunicação e consulta de outras centrais ficam em uma única subseção expansível de Gravação & Viagens. As opções permanecem disponíveis e são encontradas pela busca; tocar no resultado limpa a busca e abre a seção, expandindo os ajustes técnicos quando necessário.

Alarmes por parâmetro abre diretamente a aba Alarmes, enquanto Parâmetros e layout abre Leituras. Faixas de RPM personalizadas distingue o editor de quantidade/rotação de faixas da configuração diária de shiftlight. O painel de preferências mostra apenas o assunto selecionado, sem repetir os demais tópicos de outras categorias. O modo noturno automático tem seu destino na categoria Painel & Aparência.

Em Oficina, os dois cards que abriam a mesma lista foram reunidos em Procedimentos e testes. Em Diagnóstico, os atalhos de motor e pneus ficaram compactos para deixar as falhas em destaque; a seleção de central continua no diagnóstico.

O guia de introdução foi atualizado com cinco etapas, prévia dos cinco destinos e caminhos numerados usando os nomes atuais. Pode ser pulado, navegado para trás e revisto por Ajustes → Guia das funções. A nova edição do guia é apresentada uma vez após atualizar o teste anterior; a conclusão é salva. Não altera a animação de abertura.

A revisão foi feita por inspeção de fluxos e testes automatizados, com conferência visual de telas renderizadas, incluindo paisagem e texto ampliado. Não houve teste de usabilidade com usuários externos nem ensaio em veículo nesta revisão. Não houve alteração de protocolo, cálculo de parâmetros ou cadência de comunicação nesta revisão de interface.

## Imagens no painel de manômetros

Fundo fixo: Manômetros → engrenagem → Imagem de fundo do painel, ou Ajustes → Painel & Aparência → Fundo dos manômetros. Escolher na galeria, preencher ou mostrar inteira, ajustar escurecimento e Aplicar fundo. Remover fundo restaura o fundo normal após aplicar. A foto é copiada e reduzida, por isso não depende de uma permissão permanente da galeria. O fundo fixo é uma preferência local da instalação; não integra os arquivos antigos de exportação de layouts.

Imagem livre: Manômetros → Editar → + → Imagem livre. Escolher uma imagem e ajustar a opacidade de 0 a 100%, depois aplicar. Arrastar e redimensionar como os demais elementos. O menu ⋮ permite enviar para trás ou trazer para frente. Salvar layout mantém a alteração. A imagem livre é um elemento do layout e acompanha a exportação/importação dos manômetros. PNG mantém a transparência. Cada imagem é limitada em tamanho e não cria dependências ou consultas OBD.

A confirmação de saída passou a ser controlada diretamente pela Activity principal, com callback de retorno nativo e suporte explícito ao sistema de retorno do Android. Os controles internos mantêm prioridade de retorno. Testes adicionais pressionam os botões reais da janela da Activity e verificam encerramento, desconexão e gravação, em vez de apenas contar callbacks de uma janela isolada.

## Dock, modo noturno e primeiro uso

A navegação mantém quatro destinos na cápsula; Configurações volta a um botão independente. A composição também é usada na prévia do tema e no guia. Não há um sexto destino nem uma segunda entrada de configurações na cápsula.

O preset noturno usa preto com azul atenuado nos controles primários, secundários e terciários, incluindo chips, switches, botões, contornos e ícones HyperOS. Corrige a herança de verdes do tema dinâmico/Expressive. Cores de alerta e cores escolhidas nos manômetros preservam seu significado.

A introdução foi reduzida a cinco etapas com linguagem simples: conectar, personalizar leituras, consultar falhas e oficina, gravar/consultar registros e encontrar configurações. A última etapa explica as sete categorias. A nova revisão do guia é apresentada uma vez, e continua disponível em Guia das funções. A categoria Veículo & Centrais e a opção Temas e navegação usam nomes mais diretos para o usuário.

## Teste 5 — Picture-in-Picture somente nas configurações

O acesso ao Picture-in-Picture foi retirado do Painel e do menu dos Manômetros. O único acesso de uso fica em Configurações → Painel & Aparência → Picture-in-Picture (PiP), onde é possível escolher as leituras e abrir a janela. A dock e as demais funções permanecem disponíveis como no Teste 4.
