---

description: "Lista de tarefas da feature 001 — Controle de Finanças Pessoais (ContaCerta v1)"
---

# Tasks: Controle de Finanças Pessoais (ContaCerta v1)

**Input**: Design documents from `/specs/001-controle-financas-pessoais/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md)

**Tests**: OBRIGATÓRIOS. A constituição (Princípio III — Testes Primeiro, NÃO NEGOCIÁVEL) exige testes
de domínio antes da implementação, fixtures reais para importação/exportação, testes de integração de
sincronização e testes de UI/screenshot. Em cada fase, as tarefas de teste vêm primeiro e devem falhar
antes da implementação.

**Organization**: tarefas agrupadas por user story para implementação e teste independentes.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: user story da tarefa (US1…US8)
- Caminhos seguem a estrutura do [plan.md](plan.md). Abreviações usadas nas descrições:
  - `D/` = `domain/src/main/kotlin/br/app/contacerta/domain/`
  - `DT/` = `domain/src/test/kotlin/br/app/contacerta/domain/`
  - `DA/` = `data/src/main/kotlin/br/app/contacerta/data/`
  - `DAT/` = `data/src/test/kotlin/br/app/contacerta/data/`
  - `DAI/` = `data/src/androidTest/kotlin/br/app/contacerta/data/`
  - `A/` = `app/src/main/kotlin/br/app/contacerta/`
  - `AT/` = `app/src/test/kotlin/br/app/contacerta/`
  - `AI/` = `app/src/androidTest/kotlin/br/app/contacerta/`
- Campos com restrição são citados como `data-model.md Entidade.campo`; as restrições canônicas estão
  no [data-model.md](data-model.md) e não são repetidas aqui.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: criar o projeto Gradle multi-módulo, ferramentas de qualidade e a nuvem local.

- [X] T001 Criar `settings.gradle.kts` (módulos `:domain`, `:data`, `:app`, repositórios) e `build.gradle.kts` raiz com plugins declarados via catálogo, na raiz do repositório
- [X] T002 Criar `gradle/libs.versions.toml` com as dependências do plan.md (Compose BOM, Material 3, Navigation, Lifecycle, Hilt, Room, `net.zetetic:sqlcipher-android`, DataStore, WorkManager, Paging 3, androidx.biometric, Credential Manager + Google ID, supabase-kt auth/postgrest + Ktor OkHttp, kotlinx.serialization, kotlinx.datetime, Apache POI `poi` (só HSSF), Timber, JUnit 5, kotlin.test, Robolectric, Roborazzi, Kover, ktlint, detekt) e wrapper do Gradle em `gradle/wrapper/`
- [X] T003 [P] Criar `domain/build.gradle.kts` (plugin `kotlin("jvm")`, toolchain 17, kotlinx.datetime, JUnit 5) sem nenhuma dependência Android (Princípio IV)
- [X] T004 [P] Criar `data/build.gradle.kts` (Android library, minSdk 26, Room com `exportSchema` em `data/schemas/`, KSP, Hilt, SQLCipher, DataStore, WorkManager, Paging, supabase-kt, POI, Robolectric) dependendo de `:domain`
- [X] T005 [P] Criar `app/build.gradle.kts` (Android application `br.app.contacerta`, minSdk 26, target/compileSdk 36, Compose, Hilt, Navigation, biometric, Credential Manager, Roborazzi, Compose UI test) dependendo de `:domain` e `:data`, e `app/src/main/AndroidManifest.xml`
- [X] T006 [P] Configurar ktlint e detekt (`config/detekt/detekt.yml`, `.editorconfig`) aplicados aos três módulos no `build.gradle.kts` raiz
- [X] T007 [P] Configurar Kover no `build.gradle.kts` raiz com verificação mínima de 90% em `:domain` e 70% no total (Princípio III)
- [X] T008 [P] Atualizar `.github/workflows/ci.yml` para rodar `ktlintCheck detekt lint testDebugUnitTest koverVerify assembleDebug bundleRelease` e um job com `supabase start` + `supabase test db` (research R14)
- [X] T009 [P] Inicializar `supabase/config.toml` com Auth por e-mail OTP de 6 dígitos, expiração de 600 s, reenvio após 60 s, provedor Google, e template sem link em `supabase/templates/codigo-acesso.html` (research R6, FR-028)
- [X] T010 [P] Criar `local.properties.example` (SUPABASE_URL, SUPABASE_ANON_KEY, GOOGLE_WEB_CLIENT_ID), expor como `BuildConfig` em `data/build.gradle.kts` e garantir `local.properties` no `.gitignore`
- [X] T011 Criar a planilha de teste em `domain/src/test/resources/fixtures/planilha-teste.xlsx` (incluindo casos das divergências D1/D2) e gerar com o protótipo `docs/referencia/financas-pessoal.html` (já no repositório) os números esperados por período em `domain/src/test/resources/golden/resumos.json`, ajustando só os casos D1/D2 e sem gerar a combinação "mês + todos os anos" (D4), conforme `docs/referencia/README.md` (research R12)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: tipos de domínio, banco criptografado, preferências, casca do app e lista sugerida — base de todas as histórias.

**⚠️ CRITICAL**: nenhuma user story começa antes do fim desta fase.

### Testes da fundação (escrever primeiro, devem falhar)

- [X] T012 [P] Testar `Money` (soma/subtração exatas em centavos, limite máximo, sem `Double`) em `DT/model/MoneyTest.kt`
- [X] T013 [P] Testar parse/format pt-BR de moeda (`R$ 1.234,56`, `1234,56`, `(487,30)`, negativos→absolutos, HALF_UP, números do Excel via `BigDecimal(toString())`) em `DT/format/MoedaBrTest.kt`
- [X] T014 [P] Testar parse/format de datas (`dd/mm/aaaa`, `dd-mm-aa`, `aaaa-mm-dd`, serial do Excel com bug de 1900, 29/02/2028, datas inválidas) em `DT/format/DataBrTest.kt`
- [X] T015 [P] Testar normalização de texto (minúsculas, sem acentos, espaços colapsados) usada por nomes e descrições em `DT/filter/TextoNormalizadoTest.kt`
- [X] T016 [P] Testar a lista sugerida (10 contas, 22 categorias com os tipos do FR-017, 9 grupos com faixas do FR-015, grupos padrão) em `DT/seed/ListaSugeridaTest.kt`
- [X] T017 [P] Teste instrumentado: banco SQLCipher não abre sem a chave e a chave sobrevive a reinícios em `DAI/security/BancoCriptografadoTest.kt`

### Implementação da fundação

- [X] T018 [P] Implementar `Money` (value class sobre `Long` centavos) em `D/model/Money.kt` (research R2)
- [X] T019 [P] Implementar `MoedaBr` em `D/format/MoedaBr.kt` e `DataBr` em `D/format/DataBr.kt`
- [X] T020 [P] Implementar `TextoNormalizado` em `D/filter/TextoNormalizado.kt` (base de data-model.md `Conta.nome_norm`, `Grupo.nome_norm`, `Categoria.nome_norm`, `Subcategoria.nome_norm` e `Lançamento.descricao_norm`)
- [X] T021 Criar os modelos de domínio com KDoc em `D/model/` (`Conta.kt`, `Grupo.kt`, `Categoria.kt`, `Subcategoria.kt`, `Lancamento.kt`, `ConfigUsuario.kt`, enums), seguindo data-model.md: `Conta.nome`, `Conta.tipo`, `Conta.saldo_inicial`, `Conta.cor`, `Conta.icone`, `Conta.arquivada`, `Conta.ordem`; `Grupo.nome`, `Grupo.faixa`, `Grupo.arquivado`; `Categoria.nome`, `Categoria.tipo`, `Categoria.grupo_padrao_id`, `Categoria.arquivada`; `Subcategoria.categoria_id`, `Subcategoria.nome`, `Subcategoria.arquivada`; `Lançamento.data`, `Lançamento.tipo`, `Lançamento.conta_id`, `Lançamento.conta_vinculada_id`, `Lançamento.descricao`, `Lançamento.categoria_id`, `Lançamento.subcategoria_id`, `Lançamento.grupo_id`, `Lançamento.entrada`, `Lançamento.saida`, `Lançamento.transf_entrada`, `Lançamento.transf_saida`, `Lançamento.observacao`, `Lançamento.origem`, `Lançamento.importacao_id`, `Lançamento.transferencia_id`, `Lançamento.eh_transferencia`, `Lançamento.dedupe_key`; `config_usuario.meta_necessidades_pct`, `config_usuario.meta_desejos_pct`, `config_usuario.meta_futuro_pct`
- [X] T022 [P] Definir interfaces de repositório em `D/repo/` (`LancamentoRepository.kt`, `CadastroRepository.kt`, `ConfigRepository.kt`, `PreferenciasRepository.kt`)
- [X] T023 [P] Implementar `ListaSugerida` (dados do FR-017 e FR-015, sem nenhum lançamento — FR-026) em `D/seed/ListaSugerida.kt`
- [X] T024 [P] Implementar `KeyManager` (chave aleatória de 256 bits cifrada com chave AES-GCM do Android Keystore, arquivo privado) em `DA/security/KeyManager.kt` (research R3)
- [X] T025 Criar entidades Room com os campos de sincronização de data-model.md › Convenções (`created_at`, `updated_at`, `deleted_at`, `device_id`, `dirty`, `server_revision`) e índices `(deleted_at, data)`, `(conta_id, data)`, `(categoria_id, data)`, `descricao_norm` em `DA/db/entity/` (`ContaEntity.kt`, `GrupoEntity.kt`, `CategoriaEntity.kt`, `SubcategoriaEntity.kt`, `LancamentoEntity.kt`, `ConfigUsuarioEntity.kt`), mapeando todos os campos citados em T021 conforme data-model.md (datas como `epochDay`, valores como `Long`, `Lançamento.data` como `Int`)
- [X] T026 Criar DAOs base (CRUD, consultas por `deleted_at IS NULL`, marcação `dirty`) em `DA/db/dao/` (`ContaDao.kt`, `GrupoDao.kt`, `CategoriaDao.kt`, `SubcategoriaDao.kt`, `LancamentoDao.kt`, `ConfigUsuarioDao.kt`)
- [X] T027 Criar `ContaCertaDatabase` (versão 1, schema exportado) com `SupportOpenHelperFactory` do SQLCipher usando a chave de T024 em `DA/db/ContaCertaDatabase.kt` e `DA/db/DatabaseFactory.kt`
- [X] T028 [P] Implementar preferências do aparelho em DataStore conforme data-model.md `Preferências.periodo_mes`, `Preferências.periodo_ano`, `Preferências.tema`, `Preferências.bloqueio_ativo`, `Preferências.tempo_bloqueio_s`, `Preferências.ocultar_valores`, `Preferências.device_id`, `Preferências.primeira_abertura_concluida` em `DA/prefs/PreferenciasRepositoryImpl.kt`
- [X] T029 [P] Implementar `CadastroRepositoryImpl` base (listar/criar/renomear com `nome_norm` único entre não excluídos — FR-030a local) e `ListaSugerida` → banco em `DA/repo/CadastroRepositoryImpl.kt`
- [X] T030 [P] Implementar árvore de log de release sem descrições, valores, nomes de conta ou e-mail (research R13, FR-036) em `A/log/ReleaseLogTree.kt`
- [X] T031 [P] Criar `app/src/main/res/xml/network_security_config.xml` proibindo tráfego sem TLS em todas as APIs e `app/src/debug/res/xml/network_security_config.xml` com exceção só para `10.0.2.2`/`localhost` (Supabase local); referenciar no `AndroidManifest.xml` (Princípio I, plan.md › Segurança de rede)
- [X] T032 Configurar módulos Hilt (`DA/di/DatabaseModule.kt`, `DA/di/RepositoryModule.kt`) e `A/ContaCertaApp.kt` (`@HiltAndroidApp`, Timber)
- [X] T033 Criar a casca do app: `A/MainActivity.kt`, tema claro/escuro em `A/ui/theme/`, navegação com Visão geral, Lançamentos, Contas, Categorias/50-30-20 e Mais + botão "Novo lançamento" acessível em um toque (FR-038) em `A/ui/navigation/ContaCertaNavHost.kt`, e `app/src/main/res/values/strings.xml` em pt-BR (FR-037)
- [X] T034 [P] Criar componentes compartilhados em `A/ui/components/`: `ValorMonetario.kt` (formato pt-BR, cor verde/vermelha, ponto de extensão para ocultar valores), `CampoMoeda.kt` (aceita vírgula decimal — FR-005), `CampoData.kt`, `EstadoVazio.kt`, `EstadoErro.kt`, todos com alvos ≥ 48dp e semantics
- [X] T035 Criar onboarding da primeira abertura ("Usar lista sugerida" ou "Começar vazio", sem dados de exemplo) em `A/ui/onboarding/OnboardingScreen.kt` e `A/ui/onboarding/OnboardingViewModel.kt` (US5-1, FR-017, FR-026)

**Checkpoint**: fundação pronta — as user stories podem começar.

---

## Phase 3: User Story 1 - Registrar e gerenciar lançamentos (Priority: P1) 🎯 MVP

**Goal**: criar, editar, duplicar e excluir (com desfazer) entradas, saídas e transferências, offline.

**Independent Test**: em modo avião, criar uma entrada, uma saída e uma transferência, editar uma e excluir outra; tudo persiste após reiniciar (quickstart §2).

### Tests for User Story 1 ⚠️

- [X] T036 [P] [US1] Testar regras T1, T2 e L1 (transferência por valor ou por tipo de categoria, valores recebido/enviado, tipo derivado incl. `MISTO`) em `DT/calc/TransferenciaRuleTest.kt`
- [X] T037 [P] [US1] Testar validação do formulário (FR-002, limite de valor, conta ativa, origem ≠ destino, subcategoria da categoria) e categorias compatíveis por tipo (FR-014a) em `DT/lancamento/ValidacaoLancamentoTest.kt`
- [X] T038 [P] [US1] Testar sugestão de categoria e grupo por descrição semelhante (FR-004) e grupo padrão da categoria (US5-4) em `DT/lancamento/SugestaoCategoriaTest.kt`
- [X] T039 [P] [US1] Testar `DedupeKey` (regra I3: mesma chave para data, conta por `nome_norm`, `descricao_norm` e os quatro valores; chaves diferentes quando qualquer um muda; acentos/maiúsculas ignorados) em `DT/importacao/DedupeKeyTest.kt`
- [X] T040 [P] [US1] Testar com Robolectric: transferência grava dois lados com o mesmo `transferencia_id`, editar/excluir um lado altera os dois, `eh_transferencia` e `dedupe_key` materializados, `dirty = true` em toda gravação, desfazer exclusão reativa o registro em `DAT/repo/LancamentoRepositoryTest.kt`
- [X] T041 [P] [US1] Testar `LancamentoFormViewModel` (estados, erros por campo, duplicar com data de hoje, preservar o que foi digitado em falha de gravação) em `AT/ui/lancamentos/LancamentoFormViewModelTest.kt`
- [X] T042 [P] [US1] Compose UI test do fluxo US1-1 a US1-6 (salvar, erros nos campos, transferência, excluir com confirmação e desfazer, duplicar) em `AI/ui/lancamentos/LancamentoFluxoTest.kt`

### Implementation for User Story 1

- [X] T043 [P] [US1] Implementar `TransferenciaRule` (T1, T2) e `TipoLancamento` derivado (L1) em `D/calc/TransferenciaRule.kt`, definindo data-model.md `Lançamento.eh_transferencia` e `Lançamento.tipo`
- [X] T044 [P] [US1] Implementar `ValidacaoLancamento` e `CategoriasCompativeis` em `D/lancamento/ValidacaoLancamento.kt`, aplicando data-model.md `Lançamento.descricao`, `Lançamento.data`, `Lançamento.conta_id`, `Lançamento.conta_vinculada_id`, `Lançamento.subcategoria_id`, `Lançamento.observacao`, `Lançamento.entrada`, `Lançamento.saida`, `Lançamento.transf_entrada`, `Lançamento.transf_saida` e `Categoria.tipo`
- [X] T045 [P] [US1] Implementar `SugestaoCategoria` (regra do FR-004: descrição normalizada igual ou, se não houver, mesmas 3 primeiras palavras; lançamento mais recente vence) em `D/lancamento/SugestaoCategoria.kt`
- [X] T046 [P] [US1] Implementar `DedupeKey` (regra I3: data + `nome_norm` da conta + `descricao_norm` + quatro valores) em `D/importacao/DedupeKey.kt`, gerando data-model.md `Lançamento.dedupe_key`
- [X] T047 [US1] Implementar `LancamentoRepositoryImpl` (salvar simples e par de transferência em transação, materializar `eh_transferencia`/`tipo`/`dedupe_key`/`descricao_norm`, exclusão lógica, desfazer: reativar se não enviado ou recriar com novo `id` se o tombstone já subiu — contracts/sync-protocol.md) em `DA/repo/LancamentoRepositoryImpl.kt`
- [X] T048 [US1] Implementar casos de uso `SalvarLancamento`, `ExcluirLancamento`, `DesfazerExclusao`, `DuplicarLancamento` em `D/lancamento/CasosDeUsoLancamento.kt`
- [X] T049 [US1] Implementar `LancamentoFormViewModel` em `A/ui/lancamentos/LancamentoFormViewModel.kt` (tipo Entrada/Saída/Transferência, lista de categorias filtrada, grupo pré-selecionado, sugestão, erros por campo)
- [X] T050 [US1] Implementar `LancamentoFormScreen` (campos do FR-001, data `dd/mm/aaaa`, valor com vírgula, origem/destino em transferência, confirmação "Salvo") em `A/ui/lancamentos/LancamentoFormScreen.kt`
- [X] T051 [US1] Implementar lista básica de lançamentos (mais recentes primeiro, transferência como um item, saída em vermelho, marca "futuro", ações editar/duplicar/excluir) em `A/ui/lancamentos/LancamentosScreen.kt` e `A/ui/lancamentos/LancamentosViewModel.kt`
- [X] T052 [US1] Implementar diálogo de exclusão (descrição, data, valor) e snackbar "Desfazer" por ≥ 5 s em `A/ui/lancamentos/ExcluirLancamentoDialog.kt`
- [X] T053 [US1] Tratar falha de gravação/armazenamento cheio sem perder o formulário (edge case) em `A/ui/lancamentos/LancamentoFormViewModel.kt`
- [X] T054 [P] [US1] Screenshots Roborazzi do formulário e da lista (vazio, carregado, erro) em `AT/ui/lancamentos/LancamentosScreenshotTest.kt`
- [X] T055 [US1] Documentar no mesmo PR (Princípio VI): guia `docs/guias/lancamentos.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (regras T1/T2/L1, validação, desfazer)

**Checkpoint**: US1 funcional e testável de forma independente (MVP).

---

## Phase 4: User Story 2 - Visão geral do período (Priority: P1)

**Goal**: indicadores, gráfico mensal, rosca e ranking de categorias para o período global, lembrado entre sessões.

**Independent Test**: com a planilha de teste carregada, selecionar Março/2026 e conferir cada indicador com os valores golden (quickstart §3).

### Tests for User Story 2 ⚠️

- [X] T056 [P] [US2] Testar regra P1 do período (combinações válidas, mês com ano "Todos" → ano mais recente com dados ou atual, ano "Todos" zera o mês, rótulos) em `DT/calc/PeriodoTest.kt`
- [X] T057 [P] [US2] Testar regra R1 (receitas, despesas, resultado, transferido, quantidade; datas futuras incluídas; transferências fora) em `DT/calc/ResumoPeriodoTest.kt`
- [X] T058 [P] [US2] Testar regras R2 e R3 (12 meses do ano ou do ano mais recente com dados; 7 maiores + "Outras"; ranking de 8; empates por nome) em `DT/calc/GraficosTest.kt`
- [X] T059 [P] [US2] Golden test: resumos por período iguais ao centavo aos números do protótipo (com os ajustes D1/D2 e sem a combinação D4 de `docs/referencia/README.md`) em `domain/src/test/resources/golden/resumos.json` (SC-002) em `DT/calc/PrototipoGoldenTest.kt`
- [X] T060 [P] [US2] Testar que as agregações SQL do `ResumoDao` coincidem com o cálculo em memória do domínio para a mesma massa (research R11) em `DAT/db/ResumoDaoTest.kt`
- [X] T061 [P] [US2] Testar `VisaoGeralViewModel` (período persistido, estados vazio/carregado) em `AT/ui/visaogeral/VisaoGeralViewModelTest.kt`
- [X] T062 [P] [US2] Compose UI test da visão geral (cenários US2-1 a US2-6: indicadores, troca de período, mês com ano "Todos", estados vazios, período lembrado) em `AI/ui/visaogeral/VisaoGeralFluxoTest.kt`

### Implementation for User Story 2

- [X] T063 [P] [US2] Implementar `Periodo` e `SeletorPeriodo` (P1) em `D/calc/Periodo.kt`
- [X] T064 [P] [US2] Implementar `ResumoPeriodo` (R1) em `D/calc/ResumoPeriodo.kt`
- [X] T065 [P] [US2] Implementar `GraficoMensal` (R2) e `RankingCategorias` (R3) em `D/calc/Graficos.kt`
- [X] T066 [US2] Implementar `ResumoDao` com somas SQL por período, mês e categoria usando `eh_transferencia` em `DA/db/dao/ResumoDao.kt`
- [X] T067 [US2] Implementar persistência do período global (FR-006) em data-model.md `Preferências.periodo_mes` e `Preferências.periodo_ano` e `ResumoRepository` em `DA/repo/ResumoRepositoryImpl.kt`
- [X] T068 [P] [US2] Implementar gráfico de barras receitas × despesas com Canvas e semantics por mês em `A/ui/components/GraficoBarrasMensal.kt` (research R10)
- [X] T069 [P] [US2] Implementar gráfico de rosca com legenda (percentual e valor) e descrição acessível em `A/ui/components/GraficoRosca.kt`
- [X] T070 [US2] Implementar seletor de período global compartilhado por todas as telas em `A/ui/components/SeletorPeriodoBar.kt`
- [X] T071 [US2] Implementar `VisaoGeralViewModel` e `VisaoGeralScreen` (cards com Resultado verde/vermelho, Transferido, quantidade, gráficos, ranking com barras, estados vazios — US2-5) em `A/ui/visaogeral/`
- [X] T072 [P] [US2] Screenshots Roborazzi da visão geral (vazio, carregado, tema escuro) em `AT/ui/visaogeral/VisaoGeralScreenshotTest.kt`
- [X] T073 [US2] Documentar no mesmo PR (Princípio VI): guia `docs/guias/visao-geral.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (Periodo, ResumoPeriodo, Graficos, ResumoDao)

**Checkpoint**: US1 e US2 funcionam de forma independente.

---

## Phase 5: User Story 3 - Consultar, filtrar e ordenar lançamentos (Priority: P2)

**Goal**: busca sem acentos, filtros combinados, ordenação e totais do filtro, com rolagem fluida.

**Independent Test**: buscar "supermercado" na conta "Nubank" e conferir quantidade e totais (quickstart §4).

### Tests for User Story 3 ⚠️

- [X] T074 [P] [US3] Testar regra F1 (texto sem acentos, conta, categoria, grupo, mês, intervalo de datas, combinação com período global, totais sem transferências, ordenação e inversão) em `DT/filter/FiltroLancamentosTest.kt`
- [X] T075 [P] [US3] Testar a consulta paginada do `LancamentoDao` com filtros e a busca por `descricao_norm` em `DAT/db/LancamentoFiltroDaoTest.kt`
- [X] T076 [P] [US3] Testar `LancamentosViewModel` (aplicar, limpar filtros mantendo o período global, ordenação) em `AT/ui/lancamentos/LancamentosViewModelTest.kt`
- [X] T077 [P] [US3] Compose UI test da consulta (cenários US3-1 a US3-5: busca sem acentos, filtros combinados, rodapé, ordenar/inverter, limpar filtros) em `AI/ui/lancamentos/FiltrosFluxoTest.kt`

### Implementation for User Story 3

- [X] T078 [P] [US3] Implementar `FiltroLancamentos`, `Ordenacao` e `TotaisFiltro` em `D/filter/FiltroLancamentos.kt`
- [X] T079 [US3] Implementar consultas paginadas (Paging 3) com filtros dinâmicos e somatório do rodapé em `DA/db/dao/LancamentoFiltroDao.kt` e `DA/repo/LancamentoRepositoryImpl.kt`
- [X] T080 [US3] Evoluir `LancamentosViewModel` com filtros, ordenação e `PagingData` em `A/ui/lancamentos/LancamentosViewModel.kt`
- [X] T081 [US3] Evoluir `LancamentosScreen`: busca, painel de filtros, "Limpar filtros", cabeçalhos por dia, rodapé com quantidade e totais em `A/ui/lancamentos/LancamentosScreen.kt` e `A/ui/lancamentos/FiltrosSheet.kt`
- [X] T082 [P] [US3] Screenshots Roborazzi da lista filtrada e do painel de filtros em `AT/ui/lancamentos/FiltrosScreenshotTest.kt`
- [X] T083 [US3] Documentar no mesmo PR (Princípio VI): guia `docs/guias/consulta-e-filtros.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (FiltroLancamentos, LancamentoFiltroDao)

**Checkpoint**: US3 funcional de forma independente.

---

## Phase 6: User Story 4 - Importar planilha e exportar dados (Priority: P2)

**Goal**: importar .xlsx/.xls/.csv com resumo, modos acrescentar/substituir e desfazer; exportar CSV e XLSX.

**Independent Test**: importar a planilha de teste com várias abas e conferir o resumo e os totais (quickstart §5).

### Tests for User Story 4 ⚠️

- [X] T084 [P] [US4] Criar fixtures reais em `data/src/test/resources/fixtures/` (xlsx com abas válidas/inválidas/resumo, xls, csv com `;` e `,`, Windows-1252, datas seriais, `R$`, negativos, linhas sem data/valor, 10.000 e 50.000 linhas geradas por script em `scripts/gerar-fixtures.kts`)
- [X] T085 [P] [US4] Testar mapeamento de colunas e abas válidas (regra I1, contracts/file-formats.md) em `DT/importacao/MapeamentoColunasTest.kt`
- [X] T086 [P] [US4] Testar parsing de linhas, padrões, linhas ignoradas e cadastros novos com tipo (regra I2) em `DT/importacao/ParserLinhaTest.kt`
- [X] T087 [P] [US4] Testar plano de importação: duplicados (I3) no banco e no próprio arquivo, modos acrescentar/substituir, resumo do FR-023 em `DT/importacao/PlanoImportacaoTest.kt`
- [X] T088 [P] [US4] Testar `XlsxReader` (sharedStrings, inlineStr, datas por estilo, streaming com memória constante, cancelamento) em `DAT/files/XlsxReaderTest.kt`
- [X] T089 [P] [US4] Testar `XlsReader` (HSSF) e `CsvReader` (separador, BOM, aspas, Windows-1252) em `DAT/files/XlsCsvReaderTest.kt`
- [X] T090 [P] [US4] Testar `CsvWriter` (cabeçalho exato, BOM, `;`, CRLF, `1234,56`, transferência em duas linhas) e `XlsxWriter` (datas e números) e ida-e-volta (reimportar → 0 importados) em `DAT/files/ExportacaoTest.kt`
- [X] T091 [P] [US4] Testar importação atômica (cancelar/falhar não altera nada — I4), desfazer última importação (FR-023a) e tempo < 30 s para 10.000 linhas em `DAT/repo/ImportacaoRepositoryTest.kt`
- [X] T092 [P] [US4] Compose UI test da importação e exportação (cenários US4-1 a US4-9: seleção de arquivo com fixture, resumo, acrescentar/substituir com confirmação, erro de formato, desfazer última importação, exportar CSV) em `AI/ui/importar/ImportarFluxoTest.kt`

### Implementation for User Story 4

- [X] T093 [P] [US4] Implementar `MapeamentoColunas` (I1) em `D/importacao/MapeamentoColunas.kt`
- [X] T094 [P] [US4] Implementar `ParserLinha` (I2) em `D/importacao/ParserLinha.kt`, preenchendo data-model.md `Lançamento.origem` = `IMPORTACAO` e `Lançamento.importacao_id`
- [X] T095 [US4] Implementar `PlanoImportacao` e `ResumoImportacao` (I3, FR-023) em `D/importacao/PlanoImportacao.kt`
- [X] T096 [P] [US4] Implementar `XlsxReader` em streaming (ZIP + `XmlPullParser`) em `DA/files/XlsxReader.kt` (ADR 0003)
- [X] T097 [P] [US4] Implementar `XlsReader` com POI HSSF em `DA/files/XlsReader.kt`
- [X] T098 [P] [US4] Implementar `CsvReader` em `DA/files/CsvReader.kt`
- [X] T099 [P] [US4] Implementar `CsvWriter` e `XlsxWriter` mínimo em `DA/files/CsvWriter.kt` e `DA/files/XlsxWriter.kt`
- [X] T100 [US4] Criar entidade local `ImportacaoEntity` e DAO conforme data-model.md `Importacao.id`, `Importacao.nome_arquivo`, `Importacao.iniciada_em`, `Importacao.modo`, `Importacao.abas_lidas`, `Importacao.abas_ignoradas`, `Importacao.importados`, `Importacao.duplicados`, `Importacao.sem_data`, `Importacao.sem_valor`, `Importacao.contas_criadas`, `Importacao.categorias_criadas`, `Importacao.subcategorias_criadas`, `Importacao.grupos_criados`, `Importacao.desfeita` em `DA/db/entity/ImportacaoEntity.kt` e `DA/db/dao/ImportacaoDao.kt` (migração Room 1→2 com teste em `DAI/db/MigracaoTest.kt`)
- [X] T101 [US4] Implementar `ImportacaoRepositoryImpl` (ler em `Dispatchers.IO`, progresso por linha, cancelamento, gravação em uma transação, substituir tudo como tombstones, mescla de cadastros por nome — U1, desfazer só a última `ACRESCENTAR`) em `DA/repo/ImportacaoRepositoryImpl.kt`
- [X] T102 [US4] Implementar `ExportacaoRepositoryImpl` (lista filtrada atual → CSV/XLSX, nomes sugeridos) e `FileProvider` em `DA/repo/ExportacaoRepositoryImpl.kt` e `app/src/main/res/xml/file_paths.xml`
- [X] T103 [US4] Implementar `ImportarScreen` e `ImportarViewModel` (seletor de arquivos, progresso cancelável, escolha acrescentar/substituir com confirmação, resumo antes de confirmar, erro de formato, "Desfazer última importação") em `A/ui/importar/`
- [X] T104 [US4] Adicionar ações "Exportar CSV" e "Exportar XLSX" (salvar via SAF ou compartilhar) à lista de lançamentos em `A/ui/lancamentos/ExportarMenu.kt`
- [X] T105 [P] [US4] Screenshots Roborazzi de importação (progresso, resumo, erro) em `AT/ui/importar/ImportarScreenshotTest.kt`
- [X] T106 [US4] Documentar no mesmo PR (Princípio VI): guia `docs/guias/importacao-e-exportacao.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (formatos aceitos conforme contracts/file-formats.md, leitores e escritores)

**Checkpoint**: US4 funcional de forma independente.

---

## Phase 7: User Story 5 - Contas, categorias e grupos personalizáveis (Priority: P2)

**Goal**: CRUD de cadastros com arquivamento, exclusão com destino, grupo padrão e painel por conta com saldo atual.

**Independent Test**: criar "Carteira" com saldo inicial R$ 100,00, registrar saída de R$ 30,00 e ver saldo R$ 70,00 (quickstart §6).

### Tests for User Story 5 ⚠️

- [X] T107 [P] [US5] Testar regra S1 (saldo atual até hoje, datas futuras fora) e C1 (por conta e período) em `DT/calc/ContasTest.kt`
- [X] T108 [P] [US5] Testar exclusão com destino (FR-016), arquivamento, renomear (lançamentos exibem o novo nome), unicidade por `nome_norm` e mudança de tipo da categoria recalculando `eh_transferencia` em lote em `DAT/repo/CadastroRepositoryTest.kt`
- [X] T109 [P] [US5] Testar `ContasViewModel` e `CadastrosViewModel` em `AT/ui/contas/ContasViewModelTest.kt`
- [X] T110 [P] [US5] Compose UI test de Contas e Cadastros (cenários US5-1 a US5-6: lista sugerida ou vazia, criar/renomear/arquivar conta, excluir categoria em uso com destino, grupo padrão, card abre lista filtrada) em `AI/ui/contas/ContasFluxoTest.kt`

### Implementation for User Story 5

- [X] T111 [P] [US5] Implementar `SaldoConta` (S1) e `ResumoPorConta` (C1) em `D/calc/Contas.kt`
- [X] T112 [US5] Completar `CadastroRepositoryImpl`: arquivar/excluir com destino, ordem, `Categoria.grupo_padrao_id` e `Categoria.tipo` (data-model.md) com recálculo de `Lançamento.eh_transferencia` em lote em `DA/repo/CadastroRepositoryImpl.kt`
- [X] T113 [US5] Implementar consultas por conta (entradas, saídas, recebidas, enviadas, saldo) em `DA/db/dao/ContaResumoDao.kt`
- [X] T114 [US5] Implementar tela Contas (consolidado + card por conta; toque abre a lista filtrada pela conta — US5-6) em `A/ui/contas/ContasScreen.kt` e `A/ui/contas/ContasViewModel.kt`
- [X] T115 [US5] Implementar edição de conta (nome, tipo, saldo inicial, cor, ícone, arquivar, excluir com destino) conforme data-model.md `Conta.tipo`, `Conta.saldo_inicial`, `Conta.cor`, `Conta.icone` em `A/ui/cadastros/ContaEditScreen.kt`
- [X] T116 [US5] Implementar gestão de categorias e subcategorias (tipo, grupo padrão, arquivar, excluir com destino) em `A/ui/cadastros/CategoriasEditScreen.kt`
- [X] T117 [US5] Implementar gestão de grupos com faixa 50/30/20 (data-model.md `Grupo.faixa`) em `A/ui/cadastros/GruposEditScreen.kt`
- [X] T118 [P] [US5] Screenshots Roborazzi de Contas e Cadastros em `AT/ui/contas/ContasScreenshotTest.kt`
- [X] T119 [US5] Documentar no mesmo PR (Princípio VI): guia `docs/guias/contas-e-cadastros.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (SaldoConta, ResumoPorConta, CadastroRepository)

**Checkpoint**: US5 funcional de forma independente.

---

## Phase 8: User Story 6 - Regra 50/30/20, categorias e alertas (Priority: P3)

**Goal**: comparar despesas com metas configuráveis, gerar alertas e detalhar categorias em subcategorias.

**Independent Test**: receitas R$ 10.000,00; Necessidades R$ 6.000,00; Desejos R$ 2.000,00; Futuro R$ 1.000,00 → 60%/20%/10% e alertas (quickstart §6).

### Tests for User Story 6 ⚠️

- [X] T120 [P] [US6] Testar regra M1 (base nas receitas, faixas por grupo, ≤/≥ meta, sem receitas) em `DT/calc/Regra503020Test.kt`
- [X] T121 [P] [US6] Testar regra A1 (ordem e textos dos alertas, mensagem neutra; inclui Receitas = 0 com Despesas > 0 — divergência D5 — e ausência dos alertas de metas sem receitas) em `DT/calc/AlertasTest.kt`
- [X] T122 [P] [US6] Testar detalhamento por subcategoria com "Sem subcategoria" (FR-021) e validação das metas (soma 100) em `DT/calc/DetalheCategoriaTest.kt`
- [X] T123 [P] [US6] Compose UI test da regra 50/30/20 (cenários US6-1 a US6-5: faixas e sinalização, sem receitas, alertas, detalhe por subcategoria, ajuste de metas com soma 100%) em `AI/ui/categorias/CategoriasFluxoTest.kt`

### Implementation for User Story 6

- [X] T124 [P] [US6] Implementar `Regra503020` (M1) e `Alertas` (A1) em `D/calc/Regra503020.kt` e `D/calc/Alertas.kt`
- [X] T125 [P] [US6] Implementar `DetalheCategoria` em `D/calc/DetalheCategoria.kt`
- [X] T126 [US6] Implementar `ConfigRepositoryImpl` com data-model.md `config_usuario.meta_necessidades_pct`, `config_usuario.meta_desejos_pct`, `config_usuario.meta_futuro_pct` (sincronizável, `dirty`) em `DA/repo/ConfigRepositoryImpl.kt`
- [X] T127 [US6] Implementar tela Categorias/50-30-20 (faixas com realizado, percentual, meta e sinalização; alertas; ranking; toque abre detalhe por subcategoria) em `A/ui/categorias/CategoriasScreen.kt`, `A/ui/categorias/DetalheCategoriaScreen.kt` e `A/ui/categorias/CategoriasViewModel.kt`
- [X] T128 [US6] Implementar ajuste de metas com validação de soma 100% em `A/ui/mais/MetasScreen.kt`
- [X] T129 [P] [US6] Screenshots Roborazzi da regra 50/30/20 (com e sem receitas) em `AT/ui/categorias/CategoriasScreenshotTest.kt`
- [X] T130 [US6] Documentar no mesmo PR (Princípio VI): guia `docs/guias/regra-50-30-20.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (Regra503020, Alertas, DetalheCategoria)

**Checkpoint**: US6 funcional de forma independente.

---

## Phase 9: User Story 7 - Conta na nuvem e sincronização (Priority: P3)

**Goal**: login por código de e-mail ou Google e sincronização automática entre aparelhos sem perda nem duplicação.

**Independent Test**: lançamentos offline no aparelho A, login, aparecem no aparelho B; editar no B e conferir no A (quickstart §7).

### Tests for User Story 7 ⚠️

- [X] T131 [P] [US7] Testes pgTAP de RLS, LWW, tombstone definitivo, unicidade por `nome_norm` e `revision` crescente em `supabase/tests/rls_e_sync.test.sql`
- [X] T132 [P] [US7] Testar regras puras de LWW (updated_at, desempate por device_id, tombstone nunca reativa) e mescla por nome (U1) em `DT/sync/RegrasSyncTest.kt`
- [X] T133 [P] [US7] Testar `SyncEngine` com remoto falso: ordem push/pull, lotes, `dirty` só limpo se não mudou, conflito 409 → mescla e reapontamento, pares de transferência atômicos, cursores em `DAT/sync/SyncEngineTest.kt`
- [X] T134 [US7] Teste de integração contra Supabase local: 100 ciclos com dois aparelhos simulados (edição offline, conflito, exclusão, reconexão, lista sugerida nos dois) verificando as invariantes de contracts/sync-protocol.md (SC-007) e medindo que a alteração de um aparelho aparece no outro em ≤ 1 min com ambos online e o app em primeiro plano (SC-006) em `data/src/syncIntegrationTest/kotlin/br/app/contacerta/data/sync/SyncConvergenciaTest.kt` (source set e task `syncIntegrationTest` em `data/build.gradle.kts`)
- [X] T135 [P] [US7] Testar `AuthRepository` (envio e verificação do código, código errado/expirado, Google ID token, sessão expirada não bloqueia uso local) em `DAT/sync/AuthRepositoryTest.kt`
- [X] T136 [P] [US7] Compose UI test de login e sincronização (cenários US7-1, US7-2 e US7-6 com remoto falso: código de 6 dígitos, erro de código, indicador de estado, sincronizar agora, sair mantendo/apagando dados) em `AI/ui/conta/ContaFluxoTest.kt`

### Implementation for User Story 7

- [X] T137 [US7] Criar a migração `supabase/migrations/0001_esquema_inicial.sql` a partir de `specs/001-controle-financas-pessoais/contracts/supabase-schema.sql`
- [X] T138 [P] [US7] Implementar `RegrasSync` (LWW e mescla) em `D/sync/RegrasSync.kt`
- [X] T139 [P] [US7] Implementar cliente Supabase (Auth + Postgrest, Ktor OkHttp) e `SessaoCifrada` (sessão em arquivo cifrado com a chave do Keystore) em `DA/sync/SupabaseModule.kt` e `DA/sync/SessaoCifrada.kt`
- [X] T140 [US7] Implementar `AuthRepository` (OTP de 6 dígitos, reenvio após 60 s, Google via Credential Manager com nonce, sair mantendo ou apagando dados — US7-6) em `DA/sync/AuthRepository.kt`
- [X] T141 [US7] Criar entidades locais conforme data-model.md `SyncCursor.tabela`, `SyncCursor.ultima_revision`, `SyncLog.id`, `SyncLog.instante`, `SyncLog.resultado`, `SyncLog.codigo_erro` (retenção de 50 linhas) com migração Room 2→3 e teste em `DA/db/entity/SyncEntities.kt` e `DAI/db/MigracaoTest.kt`
- [X] T142 [US7] Implementar `SyncEngine` (push por tabela em lotes de 500, conflito de unicidade → mescla com reapontamento de `Lançamento.conta_id`, `Lançamento.conta_vinculada_id`, `Lançamento.categoria_id`, `Lançamento.subcategoria_id`, `Lançamento.grupo_id`, `Categoria.grupo_padrao_id`, `Subcategoria.categoria_id` conforme data-model.md; pull por `revision`; pares por `Lançamento.transferencia_id` em transação; primeiro login marca tudo `dirty`) em `DA/sync/SyncEngine.kt`
- [X] T143 [US7] Implementar `SyncWorker` e `SyncScheduler` (debounce de 5 s após gravações, periódico de 15 min, manual, backoff, ciclo completo imediato ao abrir/voltar ao app e pull a cada 30 s em primeiro plano — SC-006) em `DA/sync/SyncWorker.kt` e `DA/sync/SyncScheduler.kt`
- [X] T144 [US7] Implementar telas de login (e-mail → código de 6 dígitos com reenviar, botão Google) em `A/ui/conta/EntrarScreen.kt` e `A/ui/conta/EntrarViewModel.kt`
- [X] T145 [US7] Implementar "Conta e sincronização" (indicador Sincronizado/Sincronizando…/Pendente/Erro com data/hora, "Sincronizar agora", sair com manter/apagar dados, últimos erros do `SyncLog`) em `A/ui/conta/ContaSincronizacaoScreen.kt`
- [X] T146 [P] [US7] Screenshots Roborazzi de login e estados de sincronização em `AT/ui/conta/ContaScreenshotTest.kt`
- [X] T147 [US7] Documentar no mesmo PR (Princípio VI): guia `docs/guias/conta-e-sincronizacao.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (SyncEngine, regras de conflito e mescla) e atualizar `docs/adr/0002-dados-locais-com-sincronizacao.md` se algo mudar

**Checkpoint**: US7 funcional de forma independente.

---

## Phase 10: User Story 8 - Privacidade, segurança e controle dos dados (Priority: P3)

**Goal**: bloqueio por biometria, ocultar valores, proteção nos recentes, backup/restauração e exclusão da conta.

**Independent Test**: ativar bloqueio, voltar do segundo plano e exigir autenticação; backup completo restaurado em instalação limpa (quickstart §8).

### Tests for User Story 8 ⚠️

- [X] T148 [P] [US8] Testar cifra do backup (PBKDF2 600k + AES-256-GCM; senha errada falha sem alterar nada) em `DAT/backup/BackupCriptoTest.kt`
- [X] T149 [P] [US8] Testar formato e restauração (manifesto, versão, validação antes de gravar, substituir tudo com tombstones, mesclar com dedupe e U1, rollback em erro; ida-e-volta em banco limpo) conforme contracts/backup-format.md em `DAT/backup/BackupRestauracaoTest.kt`
- [X] T150 [P] [US8] Testar política de bloqueio (tempos 0/30/60/300/900 s, padrão 60, processo recriado exige desbloqueio) em `AT/seguranca/BloqueioPolicyTest.kt`
- [X] T151 [P] [US8] Testar a Edge Function `delete-account` (200, 400, 401; apaga só as linhas do usuário) em `supabase/functions/delete-account/index.test.ts`
- [X] T152 [P] [US8] Compose UI test de Segurança (cenários US8-1 a US8-6: bloqueio ao voltar, ocultar valores, gerar e restaurar backup com/sem senha, excluir conta com dupla confirmação, apagar dados deste aparelho) em `AI/ui/seguranca/SegurancaFluxoTest.kt`
- [X] T153 [P] [US8] Testar "Apagar todos os dados deste aparelho" (FR-035a: apaga banco, preferências exceto `device_id`, sessão e importações; não chama a nuvem) em `DAT/repo/ApagarDadosLocaisTest.kt`

### Implementation for User Story 8

- [X] T154 [US8] Implementar `BloqueioApp` com `ProcessLifecycleOwner` e `BiometricPrompt` (forte ou credencial; API 26–29 com fallback) usando data-model.md `Preferências.bloqueio_ativo` e `Preferências.tempo_bloqueio_s` em `A/seguranca/BloqueioApp.kt` e `A/seguranca/TelaBloqueio.kt`
- [X] T155 [US8] Proteger a miniatura dos recentes (`setRecentsScreenshotEnabled(false)` API 33+, `FLAG_SECURE` API 26–32) em `A/MainActivity.kt` (FR-034)
- [X] T156 [US8] Implementar "Ocultar valores" global a partir de data-model.md `Preferências.ocultar_valores` (`R$ ••••`, tocar para revelar) em `A/ui/components/ValorMonetario.kt`
- [X] T157 [P] [US8] Implementar `BackupCripto` em `DA/backup/BackupCripto.kt` (ADR 0004)
- [X] T158 [US8] Implementar `BackupWriter` e `BackupReader`/`RestaurarBackup` (ZIP `.contacerta`, manifesto, modos substituir/mesclar — FR-025a) em `DA/backup/BackupWriter.kt` e `DA/backup/RestaurarBackup.kt`
- [X] T159 [US8] Implementar a Edge Function `supabase/functions/delete-account/index.ts` conforme contracts/edge-functions.md
- [X] T160 [US8] Implementar "Excluir minha conta" (dupla confirmação, exige conexão, apaga dados locais só após 200) em `DA/sync/ExcluirContaRepository.kt` e `A/ui/conta/ExcluirContaDialog.kt`
- [X] T161 [US8] Implementar "Apagar todos os dados deste aparelho" (FR-035a, US8-6: dupla confirmação, funciona sem conta e offline, recria banco vazio e volta ao onboarding) em `DA/repo/ApagarDadosLocais.kt` e `A/ui/seguranca/ApagarDadosDialog.kt`
- [X] T162 [US8] Implementar tela Segurança (bloqueio e tempo, ocultar valores, backup com/sem senha e aviso, restaurar com escolha de modo, aviso sobre perda da chave, apagar dados deste aparelho) em `A/ui/seguranca/SegurancaScreen.kt` e `A/ui/seguranca/SegurancaViewModel.kt`
- [X] T163 [P] [US8] Screenshots Roborazzi de Segurança e tela de bloqueio em `AT/ui/seguranca/SegurancaScreenshotTest.kt`
- [X] T164 [US8] Documentar no mesmo PR (Princípio VI): guia `docs/guias/seguranca-e-backup.md`, seção correspondente do `README.md` e KDoc das APIs públicas novas de `:domain`/`:data` (formato conforme contracts/backup-format.md, BackupCripto, bloqueio) e atualizar `docs/adr/0004-criptografia-e-backup.md` se algo mudar

**Checkpoint**: todas as user stories funcionais.

---

## Phase 11: Polish & Cross-Cutting Concerns

**Purpose**: desempenho, acessibilidade, documentação e validação final.

- [ ] T165 [P] Criar módulo `:benchmark` com Macrobenchmark (abertura a frio < 2 s, filtro < 300 ms, rolagem sem jank com 10.000 lançamentos — SC-005) e gerar Baseline Profile em `benchmark/src/main/kotlin/br/app/contacerta/benchmark/`
- [X] T166 [P] Revisão de acessibilidade (Accessibility Scanner, TalkBack nos gráficos, fonte 200%, contraste AA, alvos ≥ 48dp — SC-009, FR-037) com correções em `A/ui/`
- [X] T167 [P] Tela "Sobre" e menu "Mais" completo (Importar/Exportar, Cadastros, Conta e sincronização, Segurança, Sobre — FR-038) em `A/ui/mais/MaisScreen.kt`
- [X] T168 [P] Revisão final da documentação (a atualização acontece em cada história): conferir `README.md` (status, como rodar), `CHANGELOG.md` gerado pelos commits, índice `docs/guias/README.md` e KDoc completo das APIs públicas de `:domain` e `:data` (Princípio VI)
- [X] T169 Verificar que nenhum dado financeiro sai do app (revisar logs, dependências e requisições — FR-036) e registrar a verificação em `docs/guias/privacidade.md`
- [X] T170 Rodar `koverVerify`, detekt, ktlint e Lint sem erros e executar todo o roteiro de [quickstart.md](quickstart.md), registrando o resultado em `specs/001-controle-financas-pessoais/checklists/validacao.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependências. T011 gera os números golden usados por T059 (protótipo já em `docs/referencia/`).
- **Foundational (Phase 2)**: depende do Setup — BLOQUEIA todas as histórias.
- **User Stories (Phases 3–10)**: dependem da fundação; seguem a ordem de prioridade P1 → P2 → P3.
- **Polish (Phase 11)**: depois das histórias desejadas.

### User Story Dependencies

- **US1 (P1)**: só a fundação. MVP.
- **US2 (P1)**: fundação; usa a gravação de lançamentos de US1 para popular dados nos testes de UI (os testes de domínio são independentes).
- **US3 (P2)**: evolui a lista criada em US1 (T051).
- **US4 (P2)**: fundação; reaproveita `DedupeKey` (T046) e a lista filtrada de US3 para exportar (T104 depende de T079).
- **US5 (P2)**: fundação; a tela de contas abre a lista filtrada de US3 (T114 depende de T081).
- **US6 (P3)**: fundação + agregações de US2 (T066).
- **US7 (P3)**: fundação; deve vir depois de US1, US4 e US5 porque sincroniza lançamentos, mescla cadastros e reaponta referências. Migração Room 2→3 depende da 1→2 (T100).
- **US8 (P3)**: backup/restauração depende das entidades da fundação e da mescla U1 (T101/T142); exclusão de conta depende de US7 (T139).

### Within Each User Story

- Testes primeiro e falhando → domínio → dados → ViewModel → tela → screenshots.
- Migrações Room em sequência: 1 (fundação) → 2 (US4) → 3 (US7).

### Parallel Opportunities

- Setup: T003–T010 em paralelo após T001–T002.
- Fundação: T012–T017 em paralelo; depois T018–T020, T022–T024, T028–T031, T034.
- Em cada história, todos os testes [P] juntos; regras de domínio [P] juntas; leitores/escritores de arquivo [P] em US4.
- Com mais de uma pessoa: após a fundação, US1 e US2 (domínio) em paralelo; US4 e US5 em paralelo após US3.

---

## Parallel Example: User Story 1

```bash
# Testes de US1 juntos (devem falhar):
Task: "T036 Testar regras T1, T2 e L1 em DT/calc/TransferenciaRuleTest.kt"
Task: "T037 Testar validação do formulário em DT/lancamento/ValidacaoLancamentoTest.kt"
Task: "T038 Testar sugestão de categoria em DT/lancamento/SugestaoCategoriaTest.kt"
Task: "T040 Testar LancamentoRepository em DAT/repo/LancamentoRepositoryTest.kt"

# Regras de domínio de US1 juntas:
Task: "T043 TransferenciaRule em D/calc/TransferenciaRule.kt"
Task: "T044 ValidacaoLancamento em D/lancamento/ValidacaoLancamento.kt"
Task: "T045 SugestaoCategoria em D/lancamento/SugestaoCategoria.kt"
Task: "T046 DedupeKey em D/importacao/DedupeKey.kt"
```

## Parallel Example: User Story 4

```bash
Task: "T088 XlsxReaderTest"  Task: "T089 XlsCsvReaderTest"  Task: "T090 ExportacaoTest"
Task: "T096 XlsxReader"      Task: "T097 XlsReader"         Task: "T098 CsvReader"   Task: "T099 CsvWriter/XlsxWriter"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1 (Setup) → Phase 2 (Foundational).
2. Phase 3 (US1).
3. **PARAR e VALIDAR**: quickstart §2 em modo avião.
4. Publicar na faixa de teste interno da Google Play.

### Incremental Delivery

1. Setup + Fundação → base pronta.
2. US1 → MVP (registrar lançamentos offline).
3. US2 → visão geral (as duas P1 completam o uso diário).
4. US3, US4, US5 → consulta, migração da planilha e cadastros (P2).
5. US6, US7, US8 → 50/30/20, nuvem e segurança (P3).
6. Cada incremento passa pelos quality gates da constituição antes do merge.

---

## Notes

- [P] = arquivos diferentes, sem dependências pendentes.
- Nenhuma tarefa cria dados de exemplo/demonstração (FR-026); fixtures existem só em `src/test`.
- Dinheiro sempre em centavos `Long`; nenhum `Double` em código de dinheiro (Princípio II).
- Commits em Conventional Commits; um PR por grupo lógico de tarefas.
- Cada PR que muda comportamento inclui a tarefa de documentação da sua história (Princípio VI).
- Toda tela principal tem teste de UI Compose e screenshots (vazio, carregado, erro) — Princípio III.
