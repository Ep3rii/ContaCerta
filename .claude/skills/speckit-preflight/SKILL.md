---
name: "speckit-preflight"
description: "Pré-voo do /speckit-implement no ContaCerta: prepara git e a branch da feature, confere JDK, Android SDK e pendências da spec. Chamado automaticamente pelo hook before_implement."
compatibility: "Requer a estrutura do Spec Kit (.specify/) e Windows com PowerShell ou Git Bash"
metadata:
  author: "contacerta"
  version: "1.0.0"
user-invocable: true
disable-model-invocation: false
---

## Objetivo

Garantir que o `/speckit-implement` comece num estado seguro e reproduzível. Rodar os passos na ordem.
Cada passo termina em **OK**, **AVISO** (segue) ou **BLOQUEIO** (para o implement e explica o que o
usuário precisa fazer). Não instalar nada no sistema; não fazer push; não alterar arquivos fora do
repositório.

## Passos

1. **Feature ativa**: rodar `.specify/scripts/powershell/check-prerequisites.ps1 -Json -RequireTasks
   -IncludeTasks` a partir da raiz. Falhou → BLOQUEIO ("rode /speckit-tasks"). Guardar `FEATURE_DIR` e o
   nome da branch esperada (nome da pasta da feature, ex.: `001-controle-financas-pessoais`).

2. **Identidade do git**: `git config user.name` e `git config user.email` precisam ter valor. Faltando
   algum → BLOQUEIO, pedindo ao usuário para configurar (não inventar nome nem e-mail).

3. **Repositório git**:
   - Se a raiz **não** é um repositório: `git init -b main`; `git add -A` (o `.gitignore` já exclui
     segredos, `local.properties` e planilhas pessoais); conferir com `git status --short` que nenhum
     arquivo de segredo (`.env*`, `*.jks`, `*.keystore`, `local.properties`, `google-services.json`,
     planilhas fora de `src/test/resources`) foi incluído — se foi, BLOQUEIO; senão, commit de base:
     `docs: especificação, plano e tarefas da feature 001` com o corpo
     `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
   - Branch: se a branch atual não é a da feature, `git switch <branch>` (ou `git switch -c <branch>`
     se não existir). Com alterações não commitadas que impeçam a troca → BLOQUEIO, listando os arquivos.
   - Nunca trabalhar direto na `main` (constituição: `main` protegida).
   - Alterações não commitadas na branch da feature → AVISO, listando-as (o commit pós-implement vai
     incluí-las).

4. **JDK**: `java -version` deve ser ≥ 17. Ausente ou menor → BLOQUEIO.

5. **Android SDK**: usar `ANDROID_HOME`/`ANDROID_SDK_ROOT`; se vazios, procurar
   `%LOCALAPPDATA%\Android\Sdk`. Não encontrado → BLOQUEIO (instalar pelo Android Studio). Encontrado e
   `local.properties` sem `sdk.dir` → criar/acrescentar `sdk.dir=` com o caminho usando barras `/` (o
   arquivo é ignorado pelo git). Conferir que existem `platforms/` e `build-tools/` → senão AVISO.

6. **Ferramentas para fases futuras** (só AVISO, nunca bloqueia):
   - Docker (`docker version`) e Supabase CLI (`supabase --version` ou `npx supabase --version`):
     necessários a partir da US7 (testes de RLS e sincronização).
   - `adb` em `<sdk>/platform-tools`: necessário para testes instrumentados.

7. **Pendências da especificação**: procurar `NEEDS CLARIFICATION`, `a confirmar`, `TODO` e `???` em
   `spec.md`, `plan.md`, `data-model.md`, `research.md`, `tasks.md` e `contracts/`. Encontrou → AVISO
   com arquivo e linha. Conferir que `docs/referencia/financas-pessoal.html` existe → senão AVISO
   (bloqueia só a tarefa do golden test).

8. **Segredos**: se `local.properties` não tiver `SUPABASE_URL`/`SUPABASE_ANON_KEY` → AVISO (necessários
   só a partir da US7). Nunca exibir valores de segredos no relatório.

## Relatório

Tabela curta com cada passo e seu estado. Se houver BLOQUEIO, dizer claramente que o
`/speckit-implement` não deve continuar e o que o usuário precisa fazer. Sem bloqueios, terminar com
"Pré-voo OK — pode implementar" e a branch atual.
