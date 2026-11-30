# FrenchDiag 3.2.5

- A imagem do Painel aparece no fundo de toda a tela principal, inclusive nas áreas vazias e nos intervalos entre os parâmetros. O cabeçalho fica translúcido quando há uma imagem.
- O Glass do Painel usa uma imagem fosca pequena, preparada fora da thread da interface e compartilhada entre os blocos. As atualizações de sensores reutilizam essa imagem; não há captura de backdrop, desfoque ou refração em tempo real por bloco.
- A opacidade continua ajustável. O novo efeito troca a refração Vitro em tempo real por uma composição estática para reduzir o custo de renderização.
- “Fundo e glass do Painel” também aparece em Configurações → Painel & Aparência.

A validação cobre o fundo com Glass ligado e desligado, o reuso da imagem entre atualizações e os testes de layouts da versão anterior. Não há medição de FPS ou teste em aparelho físico. As falhas da verificação ampliada da versão 3.2.4 continuam documentadas em validation-principal-3.2.4.json e não são consideradas resolvidas por esta alteração.
