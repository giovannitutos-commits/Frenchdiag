# FrenchDiag 3.1.34 Teste Release

- Dock Expressive sem contorno nem brilho de borda, preservando prévia ao vivo e modo translúcido/opaco.
- Motor: resumo de conexão, seleção de central, busca de sensores e gráficos recolhíveis.
- Consumidores de Motor separados dos consumidores do painel. Consultas da aba e dos gráficos deixam de ser priorizadas quando a aba está fechada. Heartbeat, alarmes, viagem e Android Auto continuam independentes; blocos CAN podem compartilhar dados.
- Falhas: resumo, botão de consulta destacado, cartões conectados com detalhes expansíveis e ações de manutenção separadas. Leitura/limpeza mantém confirmação e precondições existentes; códigos e status brutos não são traduzidos.
- Idioma no celular: Sistema, Português (Brasil), English, Español, Français, Deutsch e Italiano. Catálogos locais, sem rede em execução; alterações afetam apresentação e não bytes do protocolo.

## Tradução

Traduções assistidas por modelos Argos Translate/OPUS-MT, com revisão dos rótulos centrais e preservação de variáveis. Textos técnicos extensos ainda precisam de revisão linguística especializada. Termos sem tradução usam o original. Modelos não fazem parte do APK. Origem: https://github.com/argosopentech/argospm-index e https://www.argosopentech.com/ . Os catálogos PSA mantêm seus avisos de licença em assets. Ferramenta opcional: tools/build_translations_334.py (ctranslate2 e sentencepiece; variável FRENCHDIAG_TRANSLATION_MODELS apontando para os modelos en_es, en_it, translate-en_fr-1_9, translate-en_de-1_3 e translate-pt_en-1_9).

## Limites de validação

Build local e testes automatizados não substituem teste com adaptador e ECU reais. Não há mudança de elegibilidade ou aprovação do Android Auto nesta versão.

## Sugestões para próxima versão

1. Favoritos de sensores independentes por central, com acesso rápido na aba Motor.
2. Indicar idade de cada leitura e distinguir dado antigo de valor atual.
3. Comparação de relatórios de falhas antes/depois do reparo, mantendo status fornecido pela ECU.
4. Modo diurno de alto contraste com ajuste manual de tamanho de texto.
