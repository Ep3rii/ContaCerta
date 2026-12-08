# Pendências do ContaCerta

Atualizado em 2026-12-07. Quem resolve: 🤖 o agente · 👤 o usuário · 🤝 os dois.

**Situação:**
- Última release: **v0.4.0**. Feature 001: 169 de 170 tarefas concluídas; falta a **T165**.
- As entregas agora saem em fatias pequenas: uma mudança visível por PR, testada no celular antes da próxima.

## 1. Dependabot

- **#18 (Kotlin 2.5):** não compila com o Hilt 2.61, o mais novo. Esperar o Hilt.
- **#19 (POI 6.0):** não integrar sem testar a importação de .xls no Android 8 (ver ADR 0003).

## 2. Sincronização por arquivo na nuvem da pessoa (spec 002) 🤝 · alta

Decisão de 2026-12-07: não haverá Supabase de produção. Cada pessoa guarda um arquivo cifrado no serviço que
já usa (Drive, OneDrive, Dropbox ou outro). Até lá, o app publicado funciona só no aparelho.

Fatias: teste dos serviços → criar o arquivo → ligar outro aparelho → juntar alterações → automático → avisos de
problema → trocar ou desligar → remover o Supabase.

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

1. Spec 002, em fatias (2).
2. T165 (benchmark), assim que houver um aparelho livre.
3. Dívida técnica e itens de baixa prioridade.
