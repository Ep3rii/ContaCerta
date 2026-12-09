# Spec 011: revisar a importação antes de gravar (nível 3)

**Criada em**: 2026-12-09 · **Status**: em andamento

**Input**: "Faça o nível 3 também." O nível 3 é a correção antes de gravar: a prévia mostra as linhas com problema e
os cadastros novos, e a pessoa corrige uma por uma ou aplica uma regra para todas.

## Revisar antes de importar (no resumo)

| Parte | Hoje | Depois |
| --- | --- | --- |
| Linhas com problema | Só contadas ("sem data válida", "valor ilegível") | Listadas com aba, número da linha, descrição e o texto original; cada uma pode ser corrigida (data, valor, entrada ou saída) ou continuar ignorada |
| Categorias novas | Sempre criadas | Para cada uma: criar ou usar uma categoria existente; "Para todas" aplica uma escolha a todas |
| Contas novas | Sempre criadas | Para cada uma: criar ou usar uma conta existente |

Cada mudança refaz o resumo na hora. Nada é gravado antes de "Importar".

## Requirements

- **FR-001**: Linhas sem data válida ou com valor ilegível MUST aparecer na revisão (até 200), com o motivo.
- **FR-002**: Uma linha corrigida MUST entrar na importação como as outras, inclusive na checagem de duplicados.
- **FR-003**: Trocar uma categoria ou conta nova por uma existente MUST evitar criar o cadastro.
- **FR-004**: As peças ficam em `ui/components` e seguem a identidade visual.
