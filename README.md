# ContaCerta

App **Android** de controle de finanças pessoais: registre entradas, saídas e transferências entre
suas contas, acompanhe receitas × despesas por período, veja para onde vai seu dinheiro e compare seus
gastos com a regra **50/30/20** — funcionando sem internet e com sincronização opcional na nuvem.

> **Status**: fase de especificação. Nenhum código de app ainda. O desenvolvimento começa após a
> aprovação da spec [001](specs/001-controle-financas-pessoais/spec.md).

## Origem

O app evolui o protótipo web "Finanças Pessoal" (HTML com Visão geral, Lançamentos, Contas,
Categorias 50/30/20 e Importação de planilhas). As regras de cálculo do protótipo são preservadas e
a planilha atual pode ser importada sem perda de dados.

## Funcionalidades da v1

| Prioridade | Funcionalidade |
|------------|----------------|
| P1 | Lançamentos (entrada, saída, transferência) offline, com edição, duplicação e desfazer |
| P1 | Visão geral do período: receitas, despesas, resultado, transferido, gráficos e ranking de categorias |
| P2 | Busca, filtros combinados, ordenação e totais |
| P2 | Importação de planilhas .xlsx/.xls/.csv e exportação CSV/XLSX |
| P2 | Contas, categorias, subcategorias e grupos personalizáveis, com saldo por conta |
| P3 | Regra 50/30/20 com metas configuráveis, detalhamento por subcategoria e alertas |
| P3 | Conta na nuvem e sincronização entre aparelhos |
| P3 | Bloqueio por biometria, ocultar valores, backup completo e exclusão de conta |

Detalhes, critérios de aceite e requisitos: [spec 001](specs/001-controle-financas-pessoais/spec.md).

## Stack técnica

Kotlin · Jetpack Compose (Material 3) · Hilt · Room (SQLite criptografado) · WorkManager ·
Supabase (Auth + PostgreSQL com RLS) · minSdk 26. Justificativas em [docs/adr](docs/adr/).

## Estrutura do repositório

```text
.specify/            Spec Kit: constituição, templates e scripts
  memory/constitution.md   Princípios não negociáveis do projeto
specs/               Uma pasta por funcionalidade (spec.md, plan.md, tasks.md, ...)
docs/
  adr/               Registros de decisões de arquitetura
  processo/          Automação do GitHub e fluxo de trabalho
.github/             CI, PR automático, auto-merge, release, Dependabot, templates
scripts/             Scripts de configuração (ex.: setup-github.ps1)
app/                 (futuro) código do app Android
```

## Como trabalhamos

- **Spec-Driven Development** com o [GitHub Spec Kit](https://github.com/github/spec-kit):
  constituição → spec → plano → tarefas → implementação. Veja [CONTRIBUTING.md](CONTRIBUTING.md).
- **PR automático e auto-merge**: todo push em branch de trabalho abre um PR; ele é integrado por
  squash automaticamente quando o CI passa. Veja
  [docs/processo/automacao-github.md](docs/processo/automacao-github.md).
- **Versões e CHANGELOG** gerados automaticamente a partir de Conventional Commits.

## Princípios (resumo)

1. Seus dados primeiro: offline-first, criptografia e nenhum dado financeiro com terceiros.
2. Precisão ao centavo: dinheiro em centavos inteiros, formato pt-BR.
3. Testes primeiro: regras de cálculo cobertas antes de serem implementadas.
4. Android nativo com arquitetura limpa.
5. Interface acessível e em português.
6. Documentação detalhada e descritiva no mesmo PR que o código.
7. Simplicidade: só o que a spec pede.

Texto completo: [constituição](.specify/memory/constitution.md).
