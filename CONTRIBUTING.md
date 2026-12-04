# Como contribuir com o ContaCerta

O ContaCerta é desenvolvido com **Spec-Driven Development** usando o
[GitHub Spec Kit](https://github.com/github/spec-kit). Nenhum código é escrito antes de existir uma
especificação aprovada. Este guia descreve o ciclo completo de uma funcionalidade.

## Pré-requisitos

| Ferramenta | Uso |
|------------|-----|
| Android Studio (estável) + JDK 17 | Desenvolvimento e execução do app |
| Git e GitHub CLI (`gh`) | Versionamento, PRs |
| `specify` CLI (spec-kit) | Estrutura de specs (`uv tool install specify-cli --from git+https://github.com/github/spec-kit.git`) |
| Claude Code (ou outro agente compatível) | Executa os comandos `/speckit-*` |

## Ciclo de uma funcionalidade

| Etapa | Comando | Artefato gerado | Quem aprova |
|-------|---------|-----------------|-------------|
| 1. Princípios (só quando mudar) | `/speckit-constitution` | `.specify/memory/constitution.md` | Mantenedor |
| 2. Especificar | `/speckit-specify <descrição>` | `specs/NNN-nome/spec.md` + checklist | Mantenedor revisa o **o quê / por quê** |
| 3. Esclarecer (opcional) | `/speckit-clarify` | Seção *Clarifications* na spec | — |
| 4. Planejar | `/speckit-plan <stack/restrições>` | `plan.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md` | Mantenedor revisa o **como** |
| 5. Checklist (opcional) | `/speckit-checklist` | `checklists/*.md` | — |
| 6. Tarefas | `/speckit-tasks` | `tasks.md` (ordenado por User Story, testes primeiro) | — |
| 7. Análise (recomendado) | `/speckit-analyze` | Relatório de consistência spec × plano × tarefas | — |
| 8. Implementar | `/speckit-implement` | Código + testes | CI (`ci-ok`) |

## Fluxo Git

```powershell
git switch main; git pull
git switch -c 001-controle-financas-pessoais     # ou a branch criada pelo spec-kit
# ... commits pequenos, em Conventional Commits ...
git push -u origin 001-controle-financas-pessoais
```

O push dispara a automação: o PR é aberto, rotulado, verificado pelo CI e integrado por squash
automaticamente quando tudo passar. Detalhes em
[docs/processo/automacao-github.md](docs/processo/automacao-github.md).

### Mensagens de commit

```text
feat: adicionar filtro por grupo 50/30/20
fix: corrigir arredondamento no total de saídas
docs: documentar formato de importação da planilha
test: cobrir datas seriais do Excel na importação
```

## Regras de código (resumo da constituição)

1. **Dinheiro em centavos (`Long`)** — nunca `Double`/`Float`/`BigDecimal` para valores persistidos.
2. **Testes primeiro** — o teste falha antes do código existir. Cobertura: domínio ≥ 90%, total ≥ 70%.
3. **Domínio puro** — regras de cálculo não dependem de Android, Room ou Compose.
4. **Offline-first** — nenhuma ação do usuário depende de rede.
5. **Privacidade** — nada de descrições, valores ou nomes de contas em logs/analytics.
6. **pt-BR e acessibilidade** — textos em `strings.xml`, `contentDescription` em ícones e gráficos.
7. **Documentação no mesmo PR** — README, `docs/`, KDoc e `tasks.md` atualizados junto com o código.

## Decisões de arquitetura (ADR)

Toda decisão difícil de reverter vira um ADR em [`docs/adr/`](docs/adr/), numerado em sequência
(`NNNN-titulo.md`), com: Contexto, Decisão, Alternativas, Consequências e Status.
