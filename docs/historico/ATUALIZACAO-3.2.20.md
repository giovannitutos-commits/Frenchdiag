# FrenchDiag 3.2.20 — configuração do primeiro widget e ajustes visuais

- Desempenho visual passa a ser o último controle das configurações, antes do rodapé da versão. Título e descrição ficam em coluna, com o interruptor centralizado ao lado dentro de um cartão; cores e formas acompanham o tema.
- Configuração dos widgets reescrita em Compose/Material, usando o tema, aparência, cores e tipografia atuais do app. Cabeçalho com voltar, margens seguras para statusbar/recorte, seletores roláveis e botão Salvar fixo. Conteúdo rola em paisagem.
- Corrigida a dependência circular do primeiro widget: a lista não depende mais de existir um widget previamente adicionado nem de haver um instantâneo salvo. A tela observa a sessão compartilhada do app e os parâmetros do perfil ativo; sem sessão, consulta o catálogo do perfil selecionado. Cache só é usado como último recurso e quando pertence ao mesmo perfil.
- Ao salvar o primeiro widget, os dados podem ser publicados explicitamente antes de o launcher concluir a adição. A publicação automática sem widgets continua evitando trabalho e gravações desnecessárias.
- A escolha dos parâmetros não gera consultas OBD extras. Canais que não estão sendo lidos continuam mostrando um traço no widget.
- O botão de revelar a dock e o botão de revelar a barra superior passam a compartilhar a mesma definição de cores tonais (fundo e ícone), inclusive em temas personalizados e claro/escuro.

Resultados de testes em docs/validation-3.2.20/. Não houve teste em launcher, telefone ou veículo físicos nesta entrega.
