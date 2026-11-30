# FrenchDiag 3.2.6

- Corrigido o fechamento ao abrir Configurações → Painel & Aparência. Os atalhos de fundo/Glass e feedback agora usam referências diretas às opções, sem o índice inválido introduzido na versão anterior.
- O editor individual do Cluster em paisagem tem a altura das duas áreas delimitada pelo espaço disponível. A prévia e os controles continuam roláveis; quando a prévia chega ao fim, o restante do arraste avança pelas opções. Aplicar e Cancelar permanecem fora da área rolável.
- Testes de regressão abrem a categoria e acionam seu atalho, arrastam os controles nos dois sentidos, verificam a posição durante atualizações da prévia e arrastam sobre a prévia para alcançar as opções.

Sem teste em aparelho físico. As falhas mais antigas da verificação ampliada da versão 3.2.4 continuam registradas em validation-principal-3.2.4.json e não são consideradas resolvidas por esta versão.
