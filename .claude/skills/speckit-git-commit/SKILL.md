---
name: "speckit-git-commit"
description: "Cria um commit local em Conventional Commits com o trabalho do /speckit-implement no ContaCerta. Nunca faz push. Chamado automaticamente pelo hook after_implement, depois do /speckit-verify."
compatibility: "Requer repositório git (preparado pelo /speckit-preflight)"
metadata:
  author: "contacerta"
  version: "1.0.0"
user-invocable: true
disable-model-invocation: false
---

## Regras

- **Nunca** fazer `git push`, abrir PR ou mexer em remotos: o push dispara o PR automático e o
  auto-merge (docs/processo/automacao-github.md) e é decisão do usuário.
- Se o `/speckit-verify` desta mesma execução escreveu `VERIFY: REPROVADO` → **não commitar**; dizer que o
  trabalho ficou não commitado até os gates passarem.
- Nunca commitar na `main`. Se a branch atual for `main` → parar e orientar a rodar `/speckit-preflight`.
- Não usar `--no-verify` nem pular hooks do git.

## Passos

1. `git status --porcelain`. Sem alterações → "nada para commitar" e encerrar.
2. Conferir arquivos proibidos nas alterações: `local.properties`, `.env*`, `*.jks`, `*.keystore`,
   `keystore.properties`, `google-services.json`, planilhas fora de `src/test/resources`, e trechos com
   cara de segredo (`SUPABASE_ANON_KEY=`, `service_role`, `eyJ` longos). Encontrou → não commitar e avisar.
3. Descobrir as tarefas concluídas nesta execução: comparar `git diff -U0 -- <FEATURE_DIR>/tasks.md`
   (linhas que passaram de `- [ ]` para `- [x]`) e anotar IDs e histórias (`[USn]`).
4. Montar a mensagem (Conventional Commits, assunto em minúsculas, até 72 caracteres, em português):
   - tipo: `feat` se houver código novo de produção em `app/`, `data/` ou `domain/src/main`; `test` se só
     testes; `docs` se só documentação/specs; `build` se só Gradle/catálogo; `ci` se só `.github/`;
     `chore` nos demais casos.
   - escopo: a história (`us1`, `us2`…) quando todas as tarefas forem de uma só história; `setup` para a
     Fase 1; `fundacao` para a Fase 2; omitir se misturado.
   - corpo: lista das tarefas concluídas (`- T012 Testar Money…`, descrição encurtada) e, se o verify
     não rodou por falta de código, a linha `Quality gates: sem código Gradle ainda`.
   - última linha, separada por linha em branco:
     `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
5. `git add -A` e `git commit` com a mensagem (via arquivo temporário ou here-string, preservando
   quebras de linha).
6. Mostrar o hash curto, o assunto e lembrar: "Para abrir o PR, faça `git push -u origin <branch>`
   quando quiser".
