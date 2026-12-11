# Plano: spec 014

## Repetição com prazo (US1)

- `Lancamento.repetirAte: LocalDate?`: último dia em que pode existir uma ocorrência. Só tem valor junto com
  `repetirDia`, no lançamento mais recente da série.
- `GerarRepeticoes`: não cria a cópia se `proximaData > repetirAte`; a última cópia do prazo sai sem marca de
  repetição (a série termina limpa).
- Formulário: `FormularioLancamento.repetirMeses: String` (vazio = sem fim). O prazo vira data:
  `repetirAte = último dia do mês (data + meses − 1)`. Ao editar, os meses são recalculados a partir da data.
- Banco: coluna `lancamentos.repetir_ate` (versão 7, AutoMigration 6 → 7). Sync: `repetir_ate` no `CodecSync`,
  `FormatoBackup.VERSAO_FORMATO_MAXIMA = 6`.

## Início com mês escolhido (US2)

- `InicioViewModel` guarda `mesEscolhido: MutableStateFlow<Periodo?>` (nulo = mês atual) e usa `flatMapLatest`.
- Peça nova `SeletorDeMes` (setas e nome do mês, que abre o seletor de mês e ano que já existe).

## Relatórios (US3)

- Domínio: `relatorio/RelatorioDoPeriodo` (dados) e `relatorio/MontarRelatorio` (cálculo puro) a partir de:
  lançamentos do período, lançamentos do período anterior, cadastros, metas e compromissos.
- `relatorio/CompromissosFuturos`: soma por mês dos lançamentos futuros e projeta as repetições ativas (até 6 meses).
- `Periodo.anterior()`: mesmo tamanho, imediatamente antes (mês → mês anterior, ano → ano anterior, semana → semana
  anterior, datas → mesmo número de dias antes). `TODOS` não tem anterior.
- Repositório: `RelatorioRepository.observar(periodo, hoje)` junta tudo com as consultas que já existem.

## Exportação (US4)

- `data/files/XlsxRelatorioWriter`: planilha com várias abas, reaproveitando estilos e funções do `XlsxWriter`.
- `app/.../relatorio/RelatorioPdf`: `android.graphics.pdf.PdfDocument`, A4, sem biblioteca nova.
- Fluxo igual ao da exportação de lançamentos (salvar ou compartilhar).

## Riscos

- Arquivo de sincronização formato 6: app antigo pede atualização (como na Entrega 8).
- PDF: Robolectric não desenha de verdade; o teste do PDF é instrumentado (cabeçalho `%PDF` e número de páginas).
