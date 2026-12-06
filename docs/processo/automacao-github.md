# Automação do repositório GitHub

Este documento descreve **todas** as regras automáticas do repositório ContaCerta: como um PR nasce,
quais verificações ele precisa passar e como é integrado à `main` sem intervenção manual.
As regras derivam da [constituição](../../.specify/memory/constitution.md), seção
"Fluxo de Desenvolvimento e Qualidade".

## Visão geral do fluxo

```text
 /speckit-specify ──► branch NNN-nome ──► commits (Conventional Commits)
                                             │ git push
                                             ▼
                          [Auto PR] abre PR para main e aplica rótulos
                                             │
                          [Rótulos do PR] rotula por área alterada
                                             │
                          [CI] pr-title · docs-check · android (lint, testes, build)
                                             │
                                       ci-ok verde + conversas resolvidas
                                             │
                    merge manual (squash) pelo mantenedor ou pelo agente; branch apagada
                                             │
                          [Release] release-please abre/atualiza PR de release
                                             │ (merge manual com CI verde)
                                   tag vX.Y.Z + CHANGELOG.md + GitHub Release
                                             │
                          [Release / publicar] ambiente "producao": APK e AAB assinados no Release
```

## Workflows

| Arquivo | Gatilho | O que faz |
|---------|---------|-----------|
| [`ci.yml`](../../.github/workflows/ci.yml) | PR, push na `main`, manual | Quality gates. O job `ci-ok` agrega todos e é o único check exigido. |
| [`auto-pr.yml`](../../.github/workflows/auto-pr.yml) | push em `NNN-*`, `feat/**`, `fix/**`, `docs/**`, `refactor/**`, `test/**`, `chore/**`, `ci/**` | Cria o PR (se não existir) com título Conventional Commits, links para spec/plan/tasks, lista de commits e template. Não liga auto-merge (desativado no repositório). |
| [`labeler.yml`](../../.github/workflows/labeler.yml) | PR aberto/atualizado | Aplica rótulos `spec`, `documentacao`, `android`, `testes`, `ci` conforme [`labeler.yml`](../../.github/labeler.yml). |
| [`release.yml`](../../.github/workflows/release.yml) | push na `main`, manual | release-please: calcula a próxima versão semântica, mantém o `CHANGELOG.md` e a versão do app e cria a release; o PR de release é integrado manualmente, depois do CI verde. Em seguida, o job `publicar` (ambiente `producao`) anexa o APK e o AAB assinados. Detalhes em [releases-e-deploy.md](releases-e-deploy.md). |

### Quality gates do CI

| Job | Quando roda | Falha quando |
|-----|-------------|--------------|
| `pr-title` | PRs (exceto do Dependabot) | O título não segue Conventional Commits (`tipo: assunto em minúsculas`). O título vira a mensagem do commit squash e alimenta o CHANGELOG. |
| `docs-check` | PRs | Código de produção (`app/src/main`, `core/`, `feature/`) mudou sem nenhuma alteração em `docs/`, `specs/` ou arquivos `.md`. Exceção: rótulo `sem-doc` com justificativa. |
| `android` | Quando existe `gradlew` | ktlint, detekt, Android Lint, testes unitários, cobertura mínima (Kover) ou build debug/release falharem. Publica relatórios e o APK de debug como artefatos. |
| `ci-ok` | Sempre | Qualquer job acima falhar ou for cancelado. Jobs pulados (ex.: `android` antes de existir código) não reprovam. |

## Configurações do repositório

Aplicadas pelo script [`scripts/setup-github.ps1`](../../scripts/setup-github.ps1) (repositório
`Ep3rii/ContaCerta`, privado durante o desenvolvimento):

| Configuração | Valor | Motivo |
|--------------|-------|--------|
| Métodos de merge | Somente **squash** | Histórico linear: 1 PR = 1 commit na `main`. |
| Título do squash | Título do PR | Garante Conventional Commits na `main`. |
| Auto-merge | **Desativado** (2026-12-06) | Todo PR roda o CI completo; esperar por ele atrasava. O merge é feito pelo mantenedor ou pelo agente, só com `ci-ok` verde (constituição 1.1.0). |
| Apagar branch após merge | Sim | Repositório limpo. |
| Proteção da `main` | check `ci-ok` obrigatório, histórico linear, conversas resolvidas, sem force-push/exclusão | Nada entra sem passar nos quality gates. |
| Revisão obrigatória | Não (decisão do projeto) | O agente pode integrar sozinho implementações bem-sucedidas com CI verde. Para exigir aprovação, defina `required_approving_review_count: 1` na proteção. |
| Token padrão do Actions | Somente leitura | Princípio do menor privilégio; cada workflow declara o que precisa. |
| Ambiente `producao` | Usado só pelo job de publicação; guarda os secrets de assinatura | Chave de assinatura isolada do restante dos workflows. |
| Sobre (*About*) | Descrição, tópicos e link para as Releases; Wiki e Projects desligados | Documentação vive no repositório (`docs/`). |
| Relato privado de vulnerabilidades | Ligado | Ver [SECURITY.md](../../SECURITY.md). |

> Proteção de branch em repositório **privado** de conta pessoal requer GitHub Pro. Em conta gratuita,
> use repositório público ou aceite rodar sem proteção (o CI continua rodando, mas não bloqueia).

## Secret `AUTOMATION_TOKEN`

PRs criados pelo `GITHUB_TOKEN` padrão **não disparam** outros workflows (limitação de segurança do
GitHub) — o CI não rodaria no PR. Por isso `auto-pr.yml` e `release.yml`
usam um token próprio:

1. GitHub → *Settings* → *Developer settings* → *Fine-grained tokens* → *Generate new token*.
2. *Repository access*: somente o repositório ContaCerta.
3. *Permissions*: **Contents** e **Pull requests** = *Read and write*.
4. Validade: até 1 ano; anote para renovar.
5. Salve no repositório: `gh secret set AUTOMATION_TOKEN` (cole o token quando pedido).

Nunca coloque o token em arquivos do projeto.

Os secrets de **assinatura do app** (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) ficam no ambiente `producao`; o passo a passo está em
[releases-e-deploy.md](releases-e-deploy.md#configuração-única-da-assinatura).

## Gatilho `pull_request_target`

Desde dezembro de 2026 o GitHub bloqueia por padrão `pull_request_target` em repositórios públicos
(os runs terminam em `startup_failure`). Por isso o `labeler.yml` usa
`pull_request`. Não volte a usar `pull_request_target` sem uma política de Actions que o permita e sem
avaliar o risco de expor secrets a PRs de forks.

## Convenções

- **Branches**: `NNN-nome` (criada pelo spec-kit para cada feature), `fix/descricao`, `docs/descricao`,
  `chore/descricao`. Nunca commitar direto na `main`.
- **Commits e títulos de PR** (Conventional Commits):
  `feat:` nova funcionalidade (minor) · `fix:` correção (patch) · `docs:` · `test:` · `refactor:` ·
  `perf:` · `build:` · `ci:` · `chore:` · `feat!:` ou rodapé `BREAKING CHANGE:` (major).
- **Descrição do PR**: segue [`pull_request_template.md`](../../.github/pull_request_template.md).

## Como integrar um PR

Depois do `ci-ok` verde:

```powershell
gh pr merge <numero-do-pr> --squash --delete-branch
```

Para segurar um PR, marque-o como *Draft*: rascunhos não são integrados.
