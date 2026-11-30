# FrenchDiag Android 3.2.26

- Dock inferior mantém o estilo, seleção e ordem personalizados em tablets e multimídias.
- Largura dos destinos aumenta de forma limitada em telas amplas, sem redistribuir os espaços quando atalhos são removidos. Em janelas estreitas, a navegação pode deslizar horizontalmente.
- ColorOS mantém Painel e Configurações separados, sem grupo central vazio.
- Espaço inferior do conteúdo acompanha visibilidade da dock e altura da janela; Registros usa o mesmo cálculo.
- Oficina passa a dispor três cartões lado a lado quando há largura suficiente.
- Configurações de painel/cluster de cada orientação não foram migradas nem sobrescritas.
- Código 116, mesmo identificador br.com.frenchdiag.

Validação: revisão estática do diff; testes de regressão adicionados, não executados. A compilação Gradle 8.13 não pôde iniciar devido a rede indisponível; APK não gerado. Necessário validar em dispositivo real.
