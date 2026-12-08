# Validação final (T170): roteiro do quickstart

Registro de 2026-12-06 na branch `001-acabamento`, sobre a v0.3.0 + acabamento. Roteiro:
[quickstart.md](../quickstart.md).

Legenda:
- ✅ **automático**: coberto por teste automatizado que passou;
- ☑️ **CI**: passa no CI do GitHub (emulador próprio, API 34);
- ⏳ **manual**: depende de aparelho físico ou de um emulador dedicado (ver "Encerramento da T170").

O emulador local está em uso por outra sessão (`com.centraldejogos.app`): o app alheio toma a tela
durante os testes e causa falhas "No compose hierarchies". Por isso os testes instrumentados valem pelo
CI, onde a suíte completa passa.

## 1. Qualidade e testes automatizados

| Verificação | Resultado |
| --- | --- |
| `ktlintCheck detekt lint` | ✅ sem erros (inclui o módulo `:benchmark`) |
| `:domain:test` (regras + golden do protótipo, SC-002) | ✅ |
| `:data:testDebugUnitTest` (importação, exportação, backup, mescla, sync) | ✅ |
| `:app:testDebugUnitTest` + `verifyRoborazziDebug` (ViewModels e screenshots) | ✅ |
| `koverVerify` (≥ 90% domínio, ≥ 70% total) | ✅ |
| `assembleRelease` (R8) | ✅ |
| `connectedDebugAndroidTest` | ☑️ 31 testes no CI do PR #8; as classes também passaram localmente, em grupos |
| `supabase test db` (pgTAP) | ✅ 16 testes; ☑️ no CI |
| `:data:syncIntegrationTest` (100 ciclos, SC-007) | ✅ local (~16 s); ☑️ no CI |
| Edge Function `delete-account` | ✅ 4 testes (`node --test`); entra no CI nesta branch |

## 2. Offline e lançamentos (US1)

| Item | Cobertura |
| --- | --- |
| 1–2 Lista sugerida, saída e valores na lista | ✅ `LancamentoFluxoTest`, `CasosDeUsoLancamentoTest`, `ValidacaoLancamentoTest` |
| 3 Erros nos campos | ✅ `LancamentoFluxoTest.salvarSemCamposMostraErrosNoCampo` |
| 4 Transferência em par | ✅ `LancamentoRepositoryTest`, `TransferenciaRuleTest`, `ContasTest` |
| 5 Excluir com confirmação e desfazer | ✅ `LancamentoFluxoTest.criarSaidaExcluirComConfirmacaoEDesfazer` |
| 6 Categorias compatíveis com o tipo | ✅ `CasosDeUsoLancamentoTest`, `LancamentoFormViewModelTest` |
| Modo avião | ⏳ manual (o app não depende de rede: nenhuma tela chama a nuvem sem conta) |

## 3. Visão geral e período (US2)

✅ `VisaoGeralFluxoTest` (inclui o período lembrado), `ResumoPeriodoTest`, `PrototipoGoldenTest` (março/2026
contra o protótipo), `GraficosTest`, `PeriodoTest`, `ResumoDaoTest` e `VisaoGeralScreenshotTest` (estados vazios).

## 4. Filtros (US3) e desempenho (SC-005)

| Item | Cobertura |
| --- | --- |
| Busca sem acentos, filtros combinados, totais | ✅ `FiltrosFluxoTest`, `FiltroLancamentosTest`, `LancamentoFiltroDaoTest` |
| Abertura a frio < 2 s | ⏳ `AberturaBenchmark` pronto (`:benchmark:connectedBenchmarkReleaseAndroidTest`) |
| Filtro < 300 ms e rolagem sem travamentos | ⏳ `ListaBenchmark` pronto (10.000 lançamentos pelo semeador do `benchmarkRelease`) |
| Baseline Profile | ⏳ gerador pronto (`:app:generateBaselineProfile`); o arquivo gerado deve ser versionado |

## 5. Importação/exportação (US4, SC-003, SC-004)

✅ `ImportarFluxoTest` (resumo, reimportar sem duplicar, desfazer, arquivo corrompido, exportar CSV pela
lista e pela aba Mais), `XlsxReaderTest`/`XlsCsvReaderTest` (.xlsx do SheetJS e do Excel, .xls, .csv),
`ImportacaoRepositoryTest` (10.000 linhas em < 30 s, com a contagem de progresso) e `ExportacaoTest`.
Arquivo de 50.000 linhas no aparelho e abertura do CSV no Excel pt-BR: ⏳ manual (o formato do CSV é
conferido por teste: `;`, UTF-8 com BOM, `1234,56`).

## 6. Cadastros e 50/30/20 (US5, US6)

✅ `ContasFluxoTest` (carteira com saldo inicial, excluir com destino), `ContasTest`, `Regra503020Test` e
`CategoriasFluxoTest` (cenário do quickstart com alertas, detalhe e metas).

## 7. Nuvem e sincronização (US7, SC-006)

| Item | Cobertura |
| --- | --- |
| 1 Login por código, dados locais sobem | ✅ `SyncConvergenciaTest` (código lido do Mailpit), `AuthRepositoryTest`, ☑️ `ContaFluxoTest` |
| 2 Lista sugerida nos dois aparelhos sem duplicar | ✅ `SyncConvergenciaTest`, `SyncEngineTest` |
| 3 Edição concorrente: vence a mais recente | ✅ `SyncConvergenciaTest` (LWW), `RegrasSyncTest` |
| 4 Exclusão não volta | ✅ `SyncConvergenciaTest`, pgTAP (tombstone definitivo) |
| 5 Sair apagando dados | ✅ `AuthRepositoryTest`, ☑️ `ContaFluxoTest` |
| Propagação ≤ 1 min | ✅ medida no `SyncConvergenciaTest` (push + pull de 1 a 2 s + 5 s de espera + 30 s de intervalo) |
| Dois emuladores reais | ⏳ manual |

## 8. Segurança e backup (US8)

| Item | Cobertura |
| --- | --- |
| 1 Bloqueio ao voltar do segundo plano | ✅ `BloqueioPolicyTest`, ☑️ `SegurancaFluxoTest` (autenticador falso); biometria real ⏳ manual |
| 2 Recentes protegidos; ocultar valores | ✅ `SegurancaFluxoTest.ocultarValoresMascaraAteTocar`; miniatura ⏳ manual |
| 3 Backup com senha, senha errada, mesclar e substituir | ✅ `BackupCriptoTest`, `BackupRestauracaoTest` (ida e volta em banco limpo), `SegurancaFluxoTest.restaurarBackupProtegidoPedeSenhaEMescla` |
| 4 Excluir conta | ✅ `ApagarDadosLocaisTest`, Edge Function (4 testes), ☑️ `SegurancaFluxoTest` |
| 5 Banco ilegível sem a chave | ✅ `BancoCriptografadoTest` (instrumentado, SQLCipher) e `MigracaoTest` |
| Apagar dados deste aparelho | ✅ `ApagarDadosLocaisTest`, ☑️ `SegurancaFluxoTest` |

## 9. Acessibilidade (SC-009)

| Item | Cobertura |
| --- | --- |
| Rótulos, alvos ≥ 48dp e contraste em todas as telas | ☑️ `AcessibilidadeTest` (Accessibility Test Framework) |
| TalkBack nos gráficos | ✅ descrições textuais em `GraficoRosca` e `GraficoBarrasMensal`; leitura real ⏳ manual |
| Fonte 200% sem cortes | ✅ screenshots em 200% (R15: `TextAutoSize` nos rótulos curtos) |
| Temas claro e escuro | ✅ screenshots nos dois temas |

## Encerramento da T170

Em 2026-12-07 o mantenedor deu a T170 por concluída, porque testa cada build do app no próprio aparelho.
Não há registro item a item: os ⏳ acima mostram o que nenhum teste automático cobre, não defeitos.

## O que continua em aberto

1. Rodar `:benchmark:connectedBenchmarkReleaseAndroidTest` e `:app:generateBaselineProfile` num aparelho
   ou emulador dedicado, registrar os números aqui e versionar o Baseline Profile (T165).
2. Sincronização entre dois aparelhos com a nuvem de produção, que ainda não existe (`pendencias.md`, 2.1).
