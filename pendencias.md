# Pendências do ContaCerta

Atualizado em 2026-12-07. Quem resolve: 🤖 o agente · 👤 o usuário · 🤝 os dois.

**Situação:**
- As oito histórias da feature 001 estão na `main`. Tarefas: 169 de 170 concluídas; falta a **T165**.
- O PR da release 0.4.0 foi integrado, mas a **v0.4.0 não foi publicada**. A última release é a v0.3.0.

## 1. Ação imediata

### 1.1 GitHub Actions bloqueado por cobrança 👤 · alta
- **Problema:** desde 2026-12-08 01:20 UTC nenhum job inicia: "recent account payments have failed or your
  spending limit needs to be increased". Sem o Actions não há CI, e sem o `ci-ok` nenhum PR entra na `main`.
- **Próximo passo:** resolver em GitHub → Settings → Billing & plans.

### 1.2 Publicar a v0.4.0 🤖 · alta
- **Próximo passo:** com o Actions de volta, rodar de novo o workflow Release e conferir se a release
  `v0.4.0` tem o `.apk`, o `.aab` e o `.sha256`.

### 1.3 PRs do Dependabot 🤖 · média
- **#13, #14, #15 e #17 (actions):** reunidos na branch `ci/espaco-emulador`, com a correção da falta de
  disco que impedia o emulador do CI de iniciar.
- **#18 (Kotlin 2.5):** não compila com o Hilt 2.61, o mais novo. Esperar o Hilt.
- **#19 (POI 6.0):** não integrar sem testar a importação de .xls no Android 8 (ver ADR 0003).

---

## 2. Nuvem de produção (o APK publicado não tem conta nem sincronização)

### 2.1 Projeto Supabase de produção 🤝 · alta
- **Problema:** o repositório só tem o Supabase **local** (`supabase/config.toml`, usado pelo
  `supabase start` no CI e pelo guia de desenvolvimento). Não há projeto remoto nem procedimento para
  `supabase link`, `db push` ou `functions deploy`.
  - A migração `supabase/migrations/20261205000001_esquema_inicial.sql` e a Edge Function
    `supabase/functions/delete-account/` nunca foram publicadas fora do ambiente local.
  - A função lê `SUPABASE_URL` e `SUPABASE_SERVICE_ROLE_KEY` do ambiente
    (`supabase/functions/delete-account/index.ts:9-10`). Sem a função implantada, "Excluir minha conta"
    não funciona em produção.
- **Próximo passo:**
  - 👤 Criar o projeto em supabase.com.
  - 🤝 Rodar `supabase link --project-ref <ref>`, `supabase db push` e
    `supabase functions deploy delete-account`.
  - 🤖 Documentar o procedimento em `docs/processo/releases-e-deploy.md`, que hoje nem cita o Supabase.

### 2.2 Chaves da nuvem no build de release 🤝 · alta
- **Problema:** `data/build.gradle.kts:18` e `:33-35` leem `SUPABASE_URL`, `SUPABASE_ANON_KEY` e
  `GOOGLE_WEB_CLIENT_ID` do `local.properties` ou do ambiente e usam `""` quando não acham.
  - O passo "Gerar APK e AAB de release" (`.github/workflows/release.yml:85-90`) passa só as variáveis
    de assinatura, e o ambiente `producao` tem só os 4 secrets de assinatura.
  - Resultado: `ConfigNuvem.ativa = false` (`NuvemSupabase.kt:25`) e o app publicado mostra "Esta versão
    do app não tem a sincronização na nuvem configurada".
  - Na prática, FR-028 a FR-031 e FR-035 ficam fora do alcance de quem instala pela release.
- **Próximo passo:**
  - 👤 Cadastrar `SUPABASE_URL`, `SUPABASE_ANON_KEY` (e, quando existir, `GOOGLE_WEB_CLIENT_ID`) como
    secrets do ambiente `producao`.
  - 🤖 Acrescentar essas variáveis ao `env` do passo de build no `release.yml` e documentar.

### 2.3 Login com Google (FR-028 parcial) 👤🤝 · média
- **Problema:** o código do Credential Manager está pronto, mas o botão "Entrar com Google" aparece
  desativado:
  - `GOOGLE_WEB_CLIENT_ID` está vazio (`SyncModule.kt:92`, `EntrarScreen.kt:129-133`);
  - o provedor está desligado (`supabase/config.toml:44-48`, `[auth.external.google] enabled = false`);
  - o login nunca foi testado de ponta a ponta, e o `validacao.md` não tem linha para ele.
- **Próximo passo:**
  - 👤 No Google Cloud, criar os clients OAuth **Web** e **Android** (pacote `br.app.contacerta` + SHA-1
    da chave de produção) e ativar o provedor Google no Supabase remoto com client ID e secret.
  - 🤖 Passar `GOOGLE_WEB_CLIENT_ID` ao build de release.
  - 🤝 Testar o login num aparelho real.

---

## 3. Tarefas abertas da feature 001

### 3.1 T165: benchmark e Baseline Profile (SC-005) 🤝 · alta
- **Situação:** o módulo `:benchmark` existe (`AberturaBenchmark`, `ListaBenchmark` e
  `BaselineProfileGenerator`), mas **nunca rodou**.
  - Não há números do SC-005: abertura a frio < 2 s, filtro < 300 ms e rolagem sem travamentos com
    10.000 lançamentos.
  - Não há `baseline-prof.txt` versionado. O APK já leva o perfil das bibliotecas AndroidX, mas não o do
    app.
  - Evidência: `tasks.md:357` desmarcada; `checklists/validacao.md:51-53` com ⏳.
- **Bloqueio:** o emulador local está em uso por outro projeto. É preciso um
  emulador dedicado ou um **celular intermediário (~4 GB de RAM)** no USB.
- **Próximo passo:** rodar `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest` e
  `./gradlew :app:generateBaselineProfile`. Depois:
  - registrar a mediana e o P90 em `validacao.md`, seção 4;
  - commitar o profile gerado;
  - marcar a T165, ajustando o texto, que ainda diz "Criar módulo".

### 3.2 T170: concluída
Encerrada pelo mantenedor em 2026-12-07, com base nos testes de cada build no próprio aparelho.

### 3.3 Testes com usuários (SC-001 e SC-008) 👤 · média
- **Critérios:**
  - SC-001: registrar um lançamento em até 15 s, testado com 5 pessoas.
  - SC-008: 90% dos usuários importam a planilha e acham a maior categoria sem ajuda.
- **Situação:** dependem de teste de usabilidade com pessoas e não aparecem no `validacao.md` nem no
  quickstart (`spec.md:575` e `:592`).
- **Próximo passo:** fazer uma sessão curta com 5 pessoas usando o APK de release e registrar o resultado
  numa seção nova do `validacao.md`.

---

## 4. Funcionalidades incompletas

### 4.1 Tela para reordenar as contas 🤖 · média
- **Situação:** o data-model prevê ordenação manual (`data-model.md:33`, `Conta.ordem`) e
  `CadastroRepository.reordenarContas` existe e tem teste (`CadastroRepositoryImpl.kt:299`). Mas
  **nenhuma tela chama esse método**.
- **Histórico:** o R15 (`research.md:243`) deixou a tela "para o acabamento", e o acabamento foi
  integrado sem ela. A pendência não está em `tasks.md`.
- **Próximo passo:** na aba Contas, criar um modo "Reordenar" com arrastar e uma alternativa acessível
  (botões subir/descer para o TalkBack), ligado a `reordenarContas`, com teste de UI e screenshot.
  Atualizar o R15.

### 4.2 Lançamento MISTO não abre no formulário (FR-003 parcial) 🤝 · baixa
- **Situação:** lançamentos importados com entrada **e** saída no mesmo registro não podem ser editados
  nem duplicados, só excluídos (`CasosDeUsoLancamento.kt:242`). A decisão está no R15
  (`research.md:227`), mas a spec não prevê essa exceção.
- **Próximo passo:** 👤 decidir entre registrar a exceção no `spec.md` (FR-003 e casos de borda) ou
  🤖 oferecer na lista a ação "Separar em dois lançamentos".

---

## 5. Repositório e CI

### 5.2 Testes instrumentados instáveis e lentos no CI 🤖 · média
- **Situação:** o job "connectedDebugAndroidTest no emulador (API 34)" é o que mais falha e leva de 17 a
  23 min (timeout de 60).
  - Já falhou nos runs `47605912001` e `47608198366` do PR #10.
  - Já exigiu correções de robustez no `ContasFluxoTest`.
  - Numa execução, o runner perdeu a conexão.
- **Próximo passo:** se falhar de novo, baixar o artefato `relatorios-instrumentados` e estabilizar o
  teste. Avaliar o Test Orchestrator (`clearPackageData`) e o cache do AVD para encurtar o job.

### 5.3 `supabase/setup-cli` com `version: latest` 🤖 · baixa
- **Problema:** o job "Nuvem" do `ci.yml` sempre instala a CLI mais nova, que pode quebrar o job da nuvem sem
  nenhuma mudança no repositório.
- **Próximo passo:** fixar a versão que funciona hoje.

### 5.4 Ambiente `producao` sem aprovação manual 👤 · baixa
- **Situação:** só há regra de branch. Qualquer merge de PR de release publica o APK assinado
  (`docs/processo/releases-e-deploy.md:61-62`).
- **Próximo passo:** decidir se quer aprovar cada publicação. Se quiser, ativar Required reviewers em
  Settings → Environments → `producao`.

> Lembrete do processo: o auto-merge do GitHub está **desativado** (constituição 1.1.0). O agente faz o
> push e o merge sozinho depois de cada implementação bem-sucedida, com o `ci-ok` verde, e nunca usa
> `gh pr merge --auto`.

---

## 6. Dívida técnica

| Item | Evidência | Próximo passo | Quem |
| --- | --- | --- | --- |
| APIs depreciadas do Compose: `ListItem` antigo, `rememberModalBottomSheetState`, `PasswordVisualTransformation` | `MaisScreen.kt:94`; `SegurancaScreen.kt:180, 208, 268`; `FiltrosSheet.kt:56`; `BackupDialogs.kt:227` | Migrar numa branch própria; refazer screenshots e testes de UI e acessibilidade; conferir o campo de senha com o TalkBack | 🤖 média |
| `createAndroidComposeRule` (junit4 v1) depreciado em 9 testes instrumentados | `AcessibilidadeTest.kt:35`, `CategoriasFluxoTest.kt:41`, `ContaFluxoTest.kt:37`, `ContasFluxoTest.kt:48`, `ImportarFluxoTest.kt:45`, `FiltrosFluxoTest.kt:32`, `LancamentoFluxoTest.kt:35`, `SegurancaFluxoTest.kt:58`, `VisaoGeralFluxoTest.kt:32` | Migrar para `junit4.v2.createAndroidComposeRule`, que usa `StandardTestDispatcher` e pode exigir `waitUntil` | 🤖 baixa |
| Avisos do compilador no módulo data | `CsvReader.kt:47` (expressão `Unit` sem uso); `XlsxWriter.kt:115` (`.toLong()` redundante) | Corrigir e rodar `ExportacaoTest` e `XlsCsvReaderTest` | 🤖 baixa |
| Recursos do Gradle incompatíveis com o Gradle 10; `android.overridePathCheck=true` experimental | saída do build; `gradle.properties:9` (necessário porque o caminho local tem "é") | Rodar com `--warning-mode all`, corrigir o que for do projeto e considerar um caminho só com caracteres ASCII | 🤖 baixa |
| Kotlin preso na 2.4.21 | `research.md:220`; `libs.versions.toml:3` e `:15` (Hilt 2.61 não lê os metadados do Kotlin 2.5) | Subir Kotlin e Hilt juntos quando o Hilt suportar a 2.5 | 🤖 baixa |

---

## 7. Ambiente local (observações)

- **Emulador ocupado:** o emulador local é usado por outro projeto, que toma a tela durante os testes. Os
  testes instrumentados valem pelo CI.
- **Cache do KSP:** se o build falhar com "Number of loaded files in snapshots differs", rode
  `./gradlew --stop` e apague `app/build/kspCaches` e `data/build/kspCaches`.

## Ordem sugerida

1. Liberar o GitHub Actions (1.1), publicar a v0.4.0 (1.2) e integrar a branch `ci/espaco-emulador` (1.3).
2. Nuvem de produção: 2.1 → 2.2, com uma nova release em seguida.
3. T165 (benchmark), assim que houver um aparelho livre.
4. Tela de reordenar contas (4.1).
5. Login com Google (2.3), quando as credenciais OAuth existirem.
6. Dívida técnica e itens de baixa prioridade.
