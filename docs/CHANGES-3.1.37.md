# FrenchDiag 3.1.37 Teste Release

- Corrigido o dimensionamento das legendas da dock, incluindo Medidores. A escolha do tamanho considera a largura natural dos glifos, em vez de apenas a indicação de overflow de um parágrafo limitado. Reserva adicional de 3dp evita cortar o último caractere por arredondamento ou saliência do glifo.
- O nome completo é mantido. A medição reage à densidade, escala de fonte, largura e seleção.
- Medidores usa o ícone Material Dashboard, com versões de contorno e preenchida nas transições existentes.
- Mantidos o formato da dock, a transparência, o botão separado de Configurações e as preferências salvas.

Validação: teste de todas as seis legendas com densidade de 280dpi em largura de 393dp e escalas de fonte 1,0 / 1,3 / 1,6. Verificação de largura natural e overflow, mais regressões de navegação, prévia, temas e idiomas. Evidências em `docs/validation-3.1.37-teste-release`. Renderização local de teste; falta conferência no aparelho real.
