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

