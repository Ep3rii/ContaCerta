# Plan: revisar a importação antes de gravar (nível 3)

- Domínio: `LinhaComProblema` (aba, número, motivo, textos originais e rascunho), `LinhaCorrigida`, `Correcoes`
  (linhas corrigidas e trocas de categoria e conta); `ParserLinha.problema`, `LeituraPlanilha` guarda os problemas e
  `montar` aplica as correções; `PlanoImportacao.problemas`.
- Dados: `analisar` recebe as correções (o arquivo é relido, rápido e sem estado escondido).
- Interface: `ImportarViewModel.corrigir`, seção "Revisar antes de importar" no resumo, peça `CartaoLinhaComProblema`
  e a janela de correção.
