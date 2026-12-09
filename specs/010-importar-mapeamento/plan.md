# Plan: importar planilhas com ajuste das colunas (nível 2)

- Domínio: `MapeamentoManual` (cabeçalho, colunas, ordem da data, sentido do positivo, conta), `AbaInspecionada` e
  `InspecaoDeAba` (começo da aba, sugestão e dúvida), `DuvidaDaAba`; `ParserLinha` aceita o sentido do positivo.
- Dados: `ImportacaoRepository.inspecionar` e `analisar` com mapeamentos; `MapeamentosSalvos` guarda os ajustes por
  assinatura dos títulos (SharedPreferences, só neste aparelho).
- Interface: etapa `Mapeando`, `EdicaoDoMapa` com as mudanças puras, peça `ColunaDaPlanilha` e botão "Ajustar colunas"
  no resumo.
