# Tarefas: spec 014

## Fase 1: repetição com prazo (US1)

- [X] T001 Testes de `GerarRepeticoes` com prazo (6 meses, app fechado 1 ano, transferência, sem fim)
- [X] T002 `Lancamento.repetirAte`, `GerarRepeticoes` e `SalvarLancamento`/`CarregarFormulario` com `repetirMeses`
- [X] T003 Banco versão 7 (`repetir_ate`), mapeadores, DAO e teste de migração
- [X] T004 Sincronização e backup com `repetir_ate` (formato 6) e testes do codec
- [X] T005 Formulário: campo "Por quantos meses" ao marcar repetir (só números), textos e screenshot

## Fase 2: mês no Início (US2)

- [ ] T006 `InicioViewModel` com mês escolhido e testes
- [ ] T007 Peça `SeletorDeMes`, "Voltar para o mês atual" e screenshots

## Fase 3: relatórios (US3)

- [ ] T008 `Periodo.anterior()` com testes
- [ ] T009 `MontarRelatorio` e `CompromissosFuturos` no domínio, com testes
- [ ] T010 `RelatorioRepository` e `VisaoGeralViewModel` com o relatório
- [ ] T011 Peças dos blocos novos e screenshots da aba Relatórios

## Fase 4: exportação (US4)

- [ ] T012 `XlsxRelatorioWriter` com testes
- [ ] T013 `RelatorioPdf` e teste instrumentado
- [ ] T014 Botão "Exportar relatório" (PDF ou planilha; salvar ou compartilhar)

## Fase 5: entrega

- [ ] T015 README, guias, roadmap, pendências e notas de versão
