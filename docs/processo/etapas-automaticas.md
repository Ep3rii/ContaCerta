# Etapas automáticas do Spec Kit (hooks)

[← Documentação](../README.md)

Os comandos do Spec Kit leem [`.specify/extensions.yml`](../../.specify/extensions.yml) e executam
etapas antes e depois de rodar. As etapas do ContaCerta são comandos locais em `.claude/skills/`.

| Momento | Comando | Automática? | O que faz |
| --- | --- | --- | --- |
| Antes do `/speckit-implement` | `/speckit-preflight` | Sim | Cria o repositório git se não existir (commit de base na `main`), entra na branch da feature (`001-controle-financas-pessoais`), confere identidade do git, JDK ≥ 17 e Android SDK (preenche `sdk.dir` no `local.properties`), avisa sobre pendências na spec. Bloqueia o implement se faltar algo essencial. |
| Depois do `/speckit-implement` | `/speckit-verify` | Sim | Roda `ktlintCheck detekt lint testDebugUnitTest koverVerify` quando já existe `gradlew`. Se reprovar, o commit não é feito. |
| Depois do `/speckit-implement` | `/speckit-git-commit` | Sim | Commit local em Conventional Commits listando as tarefas concluídas. Não faz push; o push (que abre o PR automático) e o merge com CI verde vêm depois, feitos pelo agente quando a implementação passa nos gates ([automacao-github.md](automacao-github.md)). |
| Depois do `/speckit-tasks` | `/speckit-analyze` | Não (sugerida) | Análise de consistência entre spec, plano e tarefas. |

## Como ligar, desligar ou rodar à mão

- Desligar uma etapa: `enabled: false` no item do `extensions.yml`.
- Tornar uma etapa apenas sugerida: `optional: true`.
- Rodar à mão: digitar o comando (ex.: `/speckit-preflight`).

## Fluxo típico

```text
/speckit-implement
  ├─ /speckit-preflight   (git + branch + ferramentas)
  ├─ implementação das tarefas
  ├─ /speckit-verify      (quality gates locais)
  └─ /speckit-git-commit  (commit local, sem push)
git push -u origin 001-controle-financas-pessoais   ← quando você decidir abrir o PR
```
