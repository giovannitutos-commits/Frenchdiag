# 3.1.41 teste

- Mantida a abertura Compose com barra de progresso. Splash obrigatório do Android 12+ usa fundo sem logo e sai imediatamente, sem uma segunda animação do ícone.
- Manômetros exibem Mín e Máx das leituras da sessão, com conversão de unidade e pressão relativa. Rodapé compartilhado por todos os estilos numéricos, com fonte ajustada à largura.
- Correção de avanço unificada também acumula extremos. Reiniciar mín./máx. no painel limpa os valores.

Validação: XML analisado e alterações inspecionadas. Compilação e testes não executados: distribuição Gradle ausente; acesso a services.gradle.org indisponível. APK não gerado. Verificação visual em Android pendente.
