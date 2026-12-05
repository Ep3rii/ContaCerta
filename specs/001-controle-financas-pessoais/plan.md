# Implementation Plan: Controle de Finanças Pessoais (ContaCerta v1)

**Branch**: `001-controle-financas-pessoais` | **Date**: 2026-12-04 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-controle-financas-pessoais/spec.md`

## Summary

App Android nativo, offline-first, para registrar lançamentos (entrada, saída e transferência entre
contas), ver a visão geral do período, filtrar/ordenar, importar a planilha "Finanças Pessoal"
(.xlsx/.xls/.csv), exportar CSV/XLSX, gerenciar contas/categorias/grupos, comparar com a regra
50/30/20 e, opcionalmente, sincronizar com a nuvem entre aparelhos.

Abordagem técnica: Kotlin + Jetpack Compose (Material 3) em três módulos Gradle — `:domain` (Kotlin
puro, todas as regras de cálculo em centavos `Long`), `:data` (Room + SQLCipher, importação/exportação,
backup, sincronização com Supabase via WorkManager) e `:app` (UI Compose + ViewModels com `StateFlow`).
O banco local é a fonte de verdade; a nuvem (Supabase: Auth + PostgreSQL com RLS) é réplica
sincronizada por registro com "última alteração vence", exclusão lógica e mescla de cadastros por nome
normalizado. Detalhes e alternativas em [research.md](research.md).

## Technical Context

**Language/Version**: Kotlin 2.4 (K2), bytecode JVM 17 (o build roda em JDK 17+, sem toolchain fixo);
Gradle 9.9 (Kotlin DSL) com version catalog (`gradle/libs.versions.toml`); AGP 9.5 com Kotlin embutido.
Versões fixadas na implementação estão em research.md › R15.

**Primary Dependencies**: Jetpack Compose + Material 3, Navigation Compose, Lifecycle/ViewModel,
Hilt, Room, SQLCipher for Android (`net.zetetic:sqlcipher-android`), DataStore, WorkManager,
Paging 3, Timber (logs sem dados financeiros), androidx.biometric, Credential Manager (Google ID), supabase-kt (Auth + Postgrest) com Ktor,
kotlinx.serialization, kotlinx.datetime, Apache POI **somente HSSF** (leitura de .xls). Leitura/escrita
de .xlsx e CSV com código próprio (ZIP + `XmlPullParser`), gráficos com Compose `Canvas`.

**Storage**: Room/SQLite criptografado com SQLCipher (chave aleatória protegida pelo Android Keystore);
DataStore para preferências do aparelho; Supabase PostgreSQL com Row Level Security na nuvem.

**Testing**: JUnit 5 + kotlin.test no `:domain`; JUnit 4 + Robolectric e Room `MigrationTestHelper`
no `:data`; testes de integração de sincronização contra Supabase local (Supabase CLI/Docker);
Compose UI tests e Roborazzi (screenshot) no `:app`; Kover para cobertura; fixtures reais de planilha
em `data/src/test/resources/fixtures/`.

**Target Platform**: Android, minSdk 26, targetSdk 36 (exigência da Google Play em dez/2026),
compileSdk 37.1 (exigido pelo Compose); smartphones (tablets com layout adaptativo básico).

**Project Type**: mobile-app (Android) + backend gerenciado (Supabase: SQL, RLS e 1 Edge Function).

**Performance Goals**: abertura a frio < 2 s até a visão geral; filtros < 300 ms e rolagem a 60 fps
com 10.000 lançamentos; importação de 10.000 linhas < 30 s; propagação entre aparelhos ≤ 1 min.

**Constraints**: 100% offline sem conta; dinheiro só em centavos `Long`; datas `LocalDate` sem fuso;
nenhum dado financeiro em logs/analytics/terceiros; importação ≥ 50.000 linhas com progresso,
cancelável e sem travar a UI; aplicação de importação/restauração atômica (tudo ou nada).

**Scale/Scope**: uso individual; até ~100.000 lançamentos por usuário; ~15 telas; 8 user stories;
38+ requisitos funcionais.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Restrição | Como o plano atende | Status |
| --- | --- | --- |
| I. Offline-first e privacidade | Room é a fonte de verdade; nuvem opcional; SQLCipher em repouso; TLS; RLS por `user_id`; sem Crashlytics/analytics na v1; logs sem descrição/valores; backup com senha opcional (FR-025); exclusão de conta via Edge Function | ✅ |
| II. Precisão monetária | `Money` = `Long` em centavos em domínio, Room, nuvem (`bigint`), backup e sync; parsing/formatação pt-BR centralizados em `:domain`; regras puras em `:domain` | ✅ |
| III. Testes primeiro | Testes de domínio antes da implementação (ordem em `tasks.md`); cobertura Kover 90% `:domain` / 70% total; fixtures reais de planilha; integração de sync (conflito, reenvio, exclusão, mescla); UI + screenshot por tela (vazio/carregado/erro) | ✅ |
| IV. Android nativo, arquitetura limpa | Kotlin + Compose M3; `:domain` é módulo Kotlin/JVM sem Android SDK (garantido pelo build); `:data` → `:domain`; `:app` → ambos; estado imutável via `StateFlow` | ✅ |
| V. Acessível em português | Strings pt-BR em resources; alvos ≥ 48dp; contraste AA; `contentDescription`/semantics em gráficos; fonte ampliada; tema claro/escuro; confirmação em ações destrutivas | ✅ |
| VI. Documentação | spec/plan/tasks; ADR 0002 aceito e ADRs 0003 (planilhas) e 0004 (criptografia/backup) criados; KDoc nas APIs públicas de `:domain`/`:data` | ✅ |
| VII. Simplicidade | Sem bibliotecas de gráficos, sem POI completo, sem backend próprio; 3 módulos (mínimo para isolar o domínio); sem dados de exemplo (FR-026) | ✅ |
| Restrições técnicas | Hilt, Room, DataStore, WorkManager, Supabase, minSdk 26, ktlint/detekt/Lint — todos adotados | ✅ |

**Resultado (pré-pesquisa)**: aprovado, sem violações.
**Resultado (pós-design)**: aprovado — o design em [data-model.md](data-model.md) e
[contracts/](contracts/) mantém dinheiro em `bigint`/`Long`, RLS em todas as tabelas, domínio puro e
nenhuma dependência nova além das justificadas em [research.md](research.md).

## Project Structure

### Documentation (this feature)

```text
specs/001-controle-financas-pessoais/
├── spec.md              # Especificação (com Clarifications)
├── plan.md              # Este arquivo
├── research.md          # Fase 0: decisões técnicas e alternativas
├── data-model.md        # Fase 1: entidades, campos, regras e estados
├── quickstart.md        # Fase 1: roteiro de validação ponta a ponta
├── contracts/
│   ├── supabase-schema.sql    # Esquema da nuvem + RLS (contrato com o backend)
│   ├── sync-protocol.md       # Protocolo de sincronização (push/pull, conflitos, mescla)
│   ├── edge-functions.md      # Função delete-account
│   ├── file-formats.md        # Importação (planilha), exportação CSV/XLSX
│   └── backup-format.md       # Formato do backup completo (aberto e criptografado)
├── checklists/requirements.md
└── tasks.md             # Fase 2 (/speckit-tasks — não criado aqui)
```

### Source Code (repository root)

```text
settings.gradle.kts
build.gradle.kts
gradle/libs.versions.toml
config/detekt/detekt.yml

domain/                              # Kotlin/JVM puro (sem Android SDK)
└── src/
    ├── main/kotlin/br/app/contacerta/domain/
    │   ├── model/        # Money, Lancamento, Conta, Categoria, Subcategoria, Grupo, Periodo, Metas…
    │   ├── calc/         # ResumoPeriodo, TransferenciaRule, Regra503020, Alertas, SaldoConta, Rankings
    │   ├── filter/       # FiltroLancamentos, Ordenacao, TextoNormalizado
    │   ├── format/       # MoedaBr (parse/format), DataBr
    │   ├── importacao/   # Mapeamento de colunas, parsing de linhas, dedupe, plano de importação
    │   └── sync/         # Regras puras de conflito (LWW) e mescla por nome
    └── test/kotlin/…     # Testes unitários (escritos antes) + golden tests vs. protótipo

data/                                # Android library
└── src/
    ├── main/kotlin/br/app/contacerta/data/
    │   ├── db/           # Room: entities, DAOs, migrations, SQLCipher factory
    │   ├── repo/         # Repositórios (implementam interfaces de :domain)
    │   ├── files/        # XlsxReader, XlsReader (POI HSSF), CsvReader/Writer, XlsxWriter
    │   ├── backup/       # BackupWriter/Reader, criptografia AES-GCM + PBKDF2
    │   ├── sync/         # SupabaseClient, SyncEngine, SyncWorker, AuthRepository
    │   ├── security/     # KeyManager (Keystore), chave do SQLCipher
    │   └── prefs/        # DataStore (período, tema, bloqueio, ocultar valores)
    ├── test/             # Robolectric, fixtures de planilha, leitores/escritores
    └── androidTest/      # Migrações Room, SQLCipher em aparelho

app/                                 # Android application (UI)
└── src/
    ├── main/kotlin/br/app/contacerta/
    │   ├── ui/visaogeral/ ui/lancamentos/ ui/contas/ ui/categorias/ ui/mais/
    │   ├── ui/importar/ ui/cadastros/ ui/conta/ ui/seguranca/ ui/onboarding/
    │   ├── ui/components/ (gráficos Canvas, campos de moeda/data, estados vazio/erro)
    │   ├── ui/theme/
    │   └── MainActivity.kt, ContaCertaApp.kt, navegação, bloqueio do app
    ├── main/res/values/strings.xml  # pt-BR
    ├── test/             # ViewModels, Roborazzi (screenshots)
    └── androidTest/      # Compose UI tests

benchmark/                           # Macrobenchmark + Baseline Profile (só medição, fora do app)
└── src/main/kotlin/br/app/contacerta/benchmark/

data/src/syncIntegrationTest/        # source set de integração de sync contra Supabase local

scripts/gerar-fixtures.kts           # gera planilhas de teste grandes (10.000 / 50.000 linhas)

docs/guias/                          # guias de uso por funcionalidade (atualizados junto com o código)
docs/referencia/financas-pessoal.html  # protótipo de referência (SC-002)

supabase/
├── migrations/           # SQL versionado (gerado a partir de contracts/supabase-schema.sql)
├── functions/delete-account/
└── tests/                # Testes de RLS (pgTAP)

docs/adr/0002-…(aceito), 0003-leitura-escrita-de-planilhas.md, 0004-criptografia-e-backup.md
```

**Structure Decision**: aplicativo Android multi-módulo (`:domain`, `:data`, `:app`) mais a pasta
`supabase/` com o esquema da nuvem. O módulo `:domain` separado é a forma mais simples de garantir
pelo build que as regras de negócio não dependem do Android (Princípios II e IV) e de rodar seus
testes rapidamente na JVM. Não há backend próprio: Supabase cobre auth, banco e RLS; a única lógica
de servidor é a Edge Function de exclusão de conta.

## Complexity Tracking

Nenhuma violação da constituição a justificar. Observação: o módulo `:benchmark` e o source set
`syncIntegrationTest` não entram no app publicado; existem só para medir o SC-005 e testar o SC-007,
exigidos pela constituição (Desempenho; Princípio III).

## Segurança de rede

O app só se comunica por TLS (Princípio I): `network_security_config.xml` proíbe tráfego sem
criptografia em todas as APIs (no Android 8.0–8.1 ele seria permitido por padrão). A variante debug
abre exceção apenas para o Supabase local (`10.0.2.2`/`localhost`).
