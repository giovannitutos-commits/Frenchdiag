# FrenchDiag 3.1.30 — correção da tela de aparência

Corrige o fechamento ao abrir Aparência e dock na versão de teste 3.1.29.

A prévia usava painterResource em recursos XML adaptive-icon. Compose aceita nessa API vetores ou imagens rasterizadas; a abertura lançava IllegalArgumentException. A prévia agora carrega o Drawable pelo Android e o converte em bitmap, com fallback visual se o recurso não puder ser lido.

O teste AppearanceCrashTest reproduziu o erro na versão anterior. Depois da correção, verifica abertura da tela, escolha de paleta, fundos claro/escuro/sistema e acesso ao botão Aplicar personalização. As suítes de ícones e configurações também são executadas.

Pacote de instalação: br.com.frenchdiag.teste. Atualiza a versão de teste anterior e mantém os dados. Não substitui a versão principal. Versão 3.1.30-teste, código 59.

As demais mudanças e limitações da 3.1.29 estão em ATUALIZACAO-3.1.29-TESTE.md.
