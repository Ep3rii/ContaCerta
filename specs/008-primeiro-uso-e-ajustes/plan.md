# Plan: primeiro uso, títulos da regra e parcelas

- **Parcelas**: `LinhaTexto` ganha o tipo de teclado.
- **Títulos**: três colunas anuláveis em `config_usuario` (migração automática 5 → 6), `ConfigUsuario` com os nomes,
  `CodecSync` lê e grava os campos opcionais; `FormatoBackup.VERSAO_FORMATO_MAXIMA` = 5. Na interface,
  `LocalNomesFaixas` vem da configuração na raiz e `FaixaRegra.nome()` substitui o rótulo fixo.
- **Lista sugerida**: `ListaSugerida` com os bancos e as 10 categorias; a lista antiga da planilha de referência vai para
  os testes (golden), que dependem dela.
- **Primeira abertura**: peças novas em `ui/components` (cartão de boas-vindas, prévia da lista e opção em cartão).
- **Importação**: só sugestões nesta entrega.
