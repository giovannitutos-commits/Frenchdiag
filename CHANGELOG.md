# Changelog

## 3.2.28 (versionCode 118) — a validar em aparelho
- Falhas (DTC): etiqueta de gravidade (Baixa gravidade / Atenção / Pare com segurança) com símbolo e texto, não só cor; painel "Posso continuar dirigindo?"; "Descrição completa" e "Possíveis soluções" em ordem sugerida para mais de 60 códigos de motor (SAE J2012 e os já existentes); códigos sem orientação mostram o sistema/tipo/grupo do código. A confirmação antes de apagar falhas já existia e foi mantida.
- Bluetooth: nova permissão `BLUETOOTH_SCAN` (pedida junto com `BLUETOOTH_CONNECT`, `neverForLocation`) e `cancelDiscovery()` antes de conectar e adiciona terceiro método de socket (canal 1) para clones ELM327.
- ELM: leitura em bloco e espera de 3 ms (antes 1 byte por vez e 10 ms); regex do parser movida para constante.
- Serviço em primeiro plano: inclui tipo `location` quando há permissão de localização, para o GPS da viagem seguir com a tela apagada; volta a `connectedDevice` se o sistema recusar.
- Novo `ObdExtras`: parser de prontidão dos monitores (01 01), VIN (09 02), falhas pendentes/permanentes (07/0A) e quadro congelado (02) — somente camada de dados, sem tela ainda.
- Tela de conexão: bloco "O que tentar" com orientação em linguagem simples para as falhas mais comuns (`ConnectionHints`), mensagem explicando por que o botão Conectar está desabilitado, e remoção da chave "Bip por perda de leitura" duplicada (permanece no modo avançado).
- CI: assinatura privada opcional via secrets; suíte completa de testes sob demanda.
- Documentação reorganizada: notas antigas em `docs/historico/`.

Versões anteriores: `docs/historico/`.
