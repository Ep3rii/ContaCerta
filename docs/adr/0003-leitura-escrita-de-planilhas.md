# ADR 0003 — Leitura e escrita de planilhas no Android

- **Status**: Aceito
- **Data**: 2026-12-04

## Contexto

A spec 001 exige importar .xlsx, .xls e .csv da planilha "Finanças Pessoal" (FR-022), com arquivos de
50.000+ linhas sem travar o app, e exportar CSV (`;`, UTF-8 com BOM) e XLSX (FR-024). Tudo offline.

## Decisão

- **.xlsx (leitura)**: leitor próprio em streaming com `ZipFile` + `XmlPullParser` do Android. O arquivo
  escolhido é copiado para o cache do app antes da leitura: no .xlsx, `sharedStrings.xml` e `styles.xml`
  podem vir depois das abas dentro do ZIP, e o `ZipInputStream` só lê em sequência.
- **.xls (leitura)**: Apache POI 5.5.1, apenas o módulo `poi` (HSSF). A linha 5.x é compilada para Java 8 e
  é a mais usada no Android. A 6.0 foi avaliada em 2026-12-07 e não foi adotada: é compilada para Java 17 e
  usa métodos ausentes no Android 8 (API 26), inclusive no código que abre o .xls (`POIFSFileSystem`,
  `DocumentInputStream`). Só adotar depois de testar a importação de .xls num aparelho ou emulador API 26.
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
- O POI e o log4j-api referenciam `java.awt`, StAX e OSGi, que não existem no Android: as regras de R8 em
  `data/consumer-rules.pro` silenciam esses avisos e mantêm os pacotes do POI (que usa reflexão). Custo
  medido: cerca de 1,6 MB a mais no APK de release.

## Implementação (US4)

`data/.../files/`: `XlsxReader`, `XlsReader`, `CsvReader`, `CsvWriter`, `XlsxWriter`, `LeitorPlanilha`
(escolhe o leitor pela assinatura do arquivo) e `lerPlanilha` (regras I1/I2 com progresso e cancelamento).
Testes: `XlsxReaderTest` (inclui a planilha do golden test lida pelo protótipo), `XlsCsvReaderTest`,
`ExportacaoTest` (ida e volta) e `ImportacaoRepositoryTest` (10.000 linhas em cerca de 1 s).
