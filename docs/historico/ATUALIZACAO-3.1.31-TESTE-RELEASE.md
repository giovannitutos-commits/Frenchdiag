# FrenchDiag 3.1.31 — teste release do Android Auto

Versão 3.1.31-teste-release, código 60, pacote br.com.frenchdiag.teste.

Build assembleRelease com debuggable=false, testOnly ausente e assinatura com o mesmo certificado próprio usado na versão 3.1.30 Teste. Atualiza a versão de teste existente sem desinstalar e sem substituir a versão principal.

Mudanças do experimento:
- Compilação release, sem habilitação de debug e sem dependência ui-tooling da build debug. Minificação desativada para evitar outra variável na comparação.
- createHostValidator retorna ALLOW_ALL_HOSTS_VALIDATOR exclusivamente quando APPLICATION_ID é br.com.frenchdiag.teste. O ramo de produção conserva a lista de hosts da biblioteca.
- Serviço continua herdando CarAppService, exportado, com action androidx.car.app.CarAppService e categoria androidx.car.app.category.IOT. Foi adicionado o overload onCreateSession(SessionInfo), que delega à criação da sessão FrenchDiag existente.
- API mínima Car App permanece 2, devido ao uso de ConstraintManager. Descritor mantém uses name=template.
- Rodapé de configurações passa a mostrar a versão real da compilação.

Não se trata de garantia de liberação no Android Auto. Seu validador próprio pode continuar rejeitando pacotes instalados fora das fontes confiáveis. Esta build testa conjuntamente modo release e host validator de desenvolvimento, conforme solicitado. Não altera nem remove validações dentro do Android Auto.

O HostValidator aberto não deve ser promovido ao pacote de produção. Essa configuração aceita qualquer host que tente vincular o serviço de teste.

Compilar: JDK 17, SDK 35, ./gradlew assembleRelease. Artefato: app/build/outputs/apk/release/app-release.apk.
