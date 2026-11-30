# FrenchDiag 3.2.18 — legibilidade e orientações de falhas

Pacote br.com.frenchdiag. Código 108. Continua com a assinatura fornecida no projeto 3.2.17.

## Interface

- Painel: unidades maiores e com peso semibold, mínimo/máximo com menor destaque; nomes compreensíveis para comando variável, borboleta, torque, alternador e válvulas. Identificador original preservado no gráfico e no editor. Nenhuma chave de protocolo, alarme ou CSV foi renomeada; tamanhos individuais e globais continuam respeitados.
- Conexão: a fase de busca/conexão do adaptador é distinta da conexão à central, usando o retorno real da abertura do transporte. A pílula mostra Conectado quando há telemetria atual. Ao tocar, há informações e orientações, com acesso a Configurar / reconectar. O painel de detalhes pode rolar.
- CSV: cartão de superfície neutra, ações com a cor do tema e textos com cores de conteúdo correspondentes; duração HH:mm:ss a partir da primeira amostra e indicação de espera/pausa. O contador de amostras continua sendo o total da conexão (explicitado na tela); cada nova gravação cria outro arquivo. A duração pausada fica congelada na última amostra salva.
- Configurações: atalhos iniciais de conexão, parâmetros/layout, temas e gravação, com descrições; categorias completas mantidas abaixo.
- Fotografias: escurecimento existente é ajustável e a prévia agora tem valores ilustrativos para conferir contraste. Nos cards sobre foto, texto branco e fundo preto com a opacidade selecionada ajudam a manter a leitura nos modos claro e escuro.
- Cluster: grade visível durante edição, guias opcionais, prévia imediata e botão Desfazer acessível. Um gesto é uma alteração: desfazer restaura a posição anterior ao arraste/redimensionamento, incluindo mínimo/máximo e imagens; não altera a outra orientação.

## DTCs

30 códigos comuns de motor têm orientação complementar offline: significado em linguagem simples, possíveis causas e verificações iniciais. As causas são hipóteses; não há condenação automática de peças. Descrição e subtipo informados pela ECU continuam disponíveis.

Referência da lista de códigos: https://mundothp.wordpress.com/2019/02/06/principais-codigos-de-erro-no-thp/
As orientações de causas são complementares e não uma transcrição do artigo. Não foi copiada a tabela integral. P1336–P1340 só recebem orientação complementar quando um perfil MED17 está selecionado; em OBD-II genérico prevalece a descrição da ECU. Códigos sem orientação específica permanecem com a descrição da ECU ou aviso de ausência de orientação validada; notas de motor não são aplicadas a outras centrais.

Uma consulta sem códigos explica que isso não descarta problemas mecânicos nem falhas em outras centrais. Não há códigos ou causas fictícias para representar lista vazia.

## Validação

Os resultados de compilação e testes desta entrega estão em docs/validation-3.2.18/.
Não foi feita validação em telefone, adaptador ou veículo físico. Telas de verificação são renderizadas em ambiente Android de teste.
