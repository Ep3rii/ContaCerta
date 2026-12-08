# Plan: visual e layout novos

- **Tema**: `ui/theme` concentra cores, formas e tipografia; as telas usam só `MaterialTheme` e `Cartao`.
- **Fontes**: DM Sans e Inter variáveis em `res/font` (SIL OFL 1.1, licenças em `assets/licencas`, 1,1 MB antes
  da compressão). Fontes variáveis funcionam a partir do Android 8, o mínimo do app.
- **Sem mudança** no banco, na sincronização nem nas regras de cálculo; nenhuma biblioteca nova.
- **Testes**: `ContrasteTest`, screenshots dos dois temas e testes instrumentados existentes.
- **Constituição**: fonte ampliada, TalkBack e alvos de 48dp continuam obrigatórios em cada tela refeita.
