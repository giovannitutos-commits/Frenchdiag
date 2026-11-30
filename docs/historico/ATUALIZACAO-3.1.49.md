# FrenchDiag 3.1.49 — DTC por central

Na aba Falhas, selecione a central antes de Ler falhas ou Apagar falhas:
- Motor / ECU (ou emissões OBD-II);
- Câmbio;
- Direção;
- Climatização;
- Display.

A lista mostra os resultados apenas da central escolhida. A confirmação do apagamento informa esse destino. Apagar uma central não limpa o histórico em cache das demais; uma nova leitura é necessária para comprovar quais falhas continuam presentes.

Acesso às centrais secundárias usa as rotas PSA CAN já existentes. É necessário conectar com um perfil compatível. Em OBD-II genérico, a consulta/limpeza disponível é de emissões; para outras centrais, escolha o perfil correspondente em Motor e centrais. TPMS permanece somente leitura dos sensores, sem apagar DTCs.

Leitura secundária identifica o perfil exato antes de decodificar os DTCs. Apagamento secundário identifica a central e exige resposta positiva ao serviço 14. Não usa modo OBD 04 nem o bloco de data específico do motor como alternativa. A sessão do motor é restaurada pelo transporte ao finalizar a operação.

As precondições de veículo imobilizado, motor parado e ignição ligada foram mantidas. Não houve operação de diagnóstico enviada a veículo real durante o desenvolvimento.

Validação: APK release 3.1.49 compilado; 45 testes aprovados, incluindo seleção e confirmação de central, isolamento dos resultados, comandos de apagamento, pressão atmosférica/vácuo, escala, importação de layout e manômetros customizados. Validação em veículo ainda necessária.
