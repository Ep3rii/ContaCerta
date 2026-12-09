# Spec 010: importar planilhas com ajuste das colunas (nível 2)

**Criada em**: 2026-12-09 · **Status**: em andamento

**Input**: "Faça o nível 2 também." O nível 2 é a tela de mapeamento: quando o app não tem certeza, mostra as colunas da
planilha com as primeiras linhas e deixa a pessoa dizer o que é cada uma. O ajuste fica guardado para a próxima
planilha com as mesmas colunas.

## Quando a tela aparece

| Situação | O que o app faz |
| --- | --- |
| Reconheceu tudo (nível 1) | Segue direto para o resumo, como antes |
| Nenhuma aba tem cabeçalho reconhecível | Abre o ajuste na primeira aba com dados, com o que deu para adivinhar |
| Uma só coluna de valor, sem sinal negativo nem coluna de tipo nas primeiras linhas | Abre o ajuste para perguntar se os valores positivos são entradas ou saídas (ex.: fatura de cartão) |
| Já existe um ajuste guardado para essas colunas | Usa o ajuste guardado, sem perguntar |
| No resumo, a pessoa toca em "Ajustar colunas" | Abre o ajuste com o que está sendo usado |

## A tela "Ajuste as colunas"

- Aba (se houver mais de uma), linha do cabeçalho (ou "sem cabeçalho"), e cada coluna com o título e três exemplos,
  com a escolha: Ignorar, Data, Descrição, Valor, Entrada, Saída, Tipo (D/C), Conta, Categoria, Subcategoria, Grupo.
- Com uma coluna Valor: "Valores positivos são" Entradas ou Saídas.
- Com uma coluna Data: ordem Dia/mês ou Mês/dia.
- Sem coluna Conta: a conta dos lançamentos (uma das contas ou o nome da aba).
- "Continuar" só fica ativo com uma data e uma descrição ou um valor.

## Requirements

- **FR-001**: A tela MUST aparecer só nas situações da tabela; planilhas reconhecidas seguem direto.
- **FR-002**: O ajuste MUST ser guardado no aparelho pelos títulos das colunas e reaplicado sem perguntar.
- **FR-003**: Nada é gravado antes do resumo, como no resto da importação.
- **FR-004**: As peças da tela ficam em `ui/components` e seguem a identidade visual.
