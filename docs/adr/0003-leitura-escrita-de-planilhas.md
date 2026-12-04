# ADR 0003 — Leitura e escrita de planilhas no Android

- **Status**: Aceito
- **Data**: 2026-12-04

## Contexto

A spec 001 exige importar .xlsx, .xls e .csv da planilha "Finanças Pessoal" (FR-022), com arquivos de
50.000+ linhas sem travar o app, e exportar CSV (`;`, UTF-8 com BOM) e XLSX (FR-024). Tudo offline.

## Decisão

- **.xlsx (leitura)**: leitor próprio em streaming com `ZipInputStream` + `XmlPullParser` do Android.
- **.xls (leitura)**: Apache POI, apenas o módulo `poi` (HSSF).
- **.csv (leitura e escrita)**: código próprio (detecção de separador, BOM, aspas RFC 4180,
  fallback Windows-1252).
- **.xlsx (escrita)**: escritor mínimo próprio (ZIP + XML com estilos de data e número).
- Os leitores convertem números do Excel para centavos via `BigDecimal(toString())`, nunca
  multiplicando `double`.

## Alternativas consideradas

| Alternativa | Por que não |
| --- | --- |
| Apache POI completo (`poi-ooxml`) | Pesado e depende de StAX/`java.awt`, ausentes no Android |
| fastexcel-reader | Depende de StAX |
| Conversão no servidor | Quebra o offline-first e envia dados financeiros para fora (Princípio I) |
| Não suportar .xls | Viola FR-022 |

## Consequências

- Mais código próprio a testar: fixtures reais em `data/src/test/resources/fixtures/` (abas inválidas,
  datas seriais, valores com `R$`, CSV com `,` e `;`, Windows-1252, 50.000 linhas).
- Memória constante na importação de .xlsx/.csv; .xls (raro, legado) é carregado inteiro pelo HSSF.
- Dependência do POI justificada no PR que a introduzir (licença Apache 2.0).
