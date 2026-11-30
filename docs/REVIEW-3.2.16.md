# Revisão FrenchDiag 3.2.16

## Correções encontradas

- Dock ColorOS: altura com nomes reduzida de 76 para 64 dp; botões laterais menores deixam mais largura para os quatro destinos centrais. Removido o recorte de cada item que podia atingir os nomes. O círculo de seleção mede 32 dp e o texto continua separado.
- Gravação CSV: cartão com superfície neutra, texto de alto contraste, ações que podem quebrar linha em telas estreitas, indicação clara do estado e explicação para o botão de evento desativado.
- Contraste geral: ícones vetoriais agora respeitam a cor de conteúdo fornecida pelo botão ou superfície. Cores de destaque muito claras ou escuras são ajustadas em luminosidade para manter leitura sobre superfícies de controles. Corrigido também o contraste dos ícones de categorias.
- Ícones temáticos Android 13+: restaurada a camada monocromática nas 142 variantes adaptativas do ícone do app.
- Guia das funções: os 12 assuntos estão agrupados na ordem Painel, Cluster, Diagnóstico, Oficina, Registros e Configurações. O seletor permite acesso direto.

## Verificação

332 testes automatizados cobertos, sem falhas no conjunto final validado, em 80 classes. Incluem conexão simulada, reconexão, protocolos, telemetria, falhas, persistência, CSV, layouts, ícones e testes de interface.

A revisão visual verificou a dock em larguras de 320, 360 e 393 dp; a gravação nos temas claro e escuro com destaque rosa, branco, preto e verde; e a herança real de cor dos ícones. Os relatórios XML finais estão em validation-3.2.16.

Durante a execução ampla foram atualizadas expectativas antigas de sete classes de testes: suporte atual a idiomas, migração HyperOS para Expressive, remoção do cabeçalho circular, valores de tamanho herdados, seleção de parâmetros compartilhada entre orientações, preservação de layouts existentes e simulação de ECU com RPM válido. A conexão interrompida manualmente continua parada até uma tentativa explícita do usuário.

A validação usou testes locais e adaptadores simulados. Não houve teste com veículo físico nesta revisão.
