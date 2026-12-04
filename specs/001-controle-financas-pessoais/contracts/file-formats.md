# Contrato: Formatos de arquivo — importação e exportação

Interface do app com arquivos do usuário (planilha "Finanças Pessoal", Excel). Requisitos: FR-022–FR-024,
US4, SC-003, SC-004. Decisões em [research.md](../research.md) (R4, R5).

## Importação

### Arquivos aceitos

| Extensão | Leitura | Observações |
| --- | --- | --- |
| `.xlsx` | leitor próprio em streaming | todas as abas; strings compartilhadas e inline; datas por estilo numérico |
| `.xls` | Apache POI HSSF | todas as abas |
| `.csv` | leitor próprio | uma "aba" com o nome do arquivo sem extensão; separador `;`, `,` ou tab detectado na 1ª linha; UTF-8 (com ou sem BOM) ou Windows-1252 |

### Abas

- Válida: a **primeira linha** contém colunas cujo nome normalizado é `data` e `descricao`.
- Inválida (cabeçalho em outra linha, abas de resumo, abas vazias): ignorada e listada no resumo.
- Nenhuma aba válida ou arquivo ilegível: nada é alterado; mensagem com o formato esperado (US4-8).

### Colunas reconhecidas (nome normalizado: minúsculas, sem acentos, sem pontuação, espaços colapsados)

| Campo | Nomes aceitos | Ausente → padrão |
| --- | --- | --- |
| data | `data` | obrigatória |
| descricao | `descricao` | obrigatória |
| conta | `conta` | nome da aba |
| categoria | `categoria` | "Não Classificado" |
| subcategoria | `subcategoria` | vazia |
| entrada | `entrada` | 0 |
| saida | `saida` | 0 |
| transf_entrada | `transf entrada`, `transferencia entrada` | 0 |
| transf_saida | `transf saida`, `transferencia saida` | 0 |
| conta_vinculada | `conta vinculada` | vazia |
| grupo | `grupo`, `grupo 50 30 20` | "A classificar" |

Colunas desconhecidas são ignoradas.

### Datas

| Formato | Exemplo |
| --- | --- |
| `dd/mm/aaaa` | `10/03/2026` |
| `dd-mm-aa` | `10-03-26` → 2026 (aa 00–69 → 20aa; 70–99 → 19aa) |
| `aaaa-mm-dd` | `2026-03-10` |
| serial do Excel | `46091` (sistema 1900, com o bug do 29/02/1900) |
| célula de data do .xlsx/.xls | convertida para data de calendário, sem fuso |

Data inválida (ex.: `31/02/2026`) → linha ignorada como "sem data".

### Valores

Aceitos: `R$ 1.234,56`, `1.234,56`, `1234,56`, `1234.56` (só quando houver um único ponto e 1–2 casas),
`-487,30`, `(487,30)`, números da célula. Negativos viram absolutos. Vazio = 0. Mais de 2 casas →
arredonda HALF_UP para centavos. Valor > R$ 999.999.999,99 → linha ignorada e contada como inválida.

### Resumo antes de confirmar (FR-023)

Abas lidas e ignoradas (com nomes), lançamentos a importar, duplicados ignorados (modo acrescentar),
linhas sem data, linhas sem valor, linhas inválidas, contas/categorias/subcategorias/grupos que serão
criados. Botões: "Importar" e "Cancelar". Se já houver lançamentos: escolha "Acrescentar (sem
duplicados)" ou "Substituir tudo" (com confirmação explícita).

## Exportação CSV (FR-024, US4-7, SC-004)

- Codificação UTF-8 **com BOM**; separador `;`; quebra de linha CRLF; campos com `;`, aspas ou quebra
  de linha entre aspas duplas (aspas internas duplicadas).
- Cabeçalho exato:

```text
Data;Conta;Descrição;Categoria;Subcategoria;Entrada;Saída;Transf Entrada;Transf Saída;Conta Vinculada;Grupo 50/30/20
```

- `Data` em `dd/mm/aaaa`; valores com vírgula decimal, sem símbolo e sem separador de milhar
  (`1234,56`); valor zero exportado como célula vazia; nomes atuais de conta/categoria/grupo.
- Uma linha por lançamento; transferência criada no app sai em **duas linhas** (FR-001a).
- Conteúdo = lista filtrada atual (período global + filtros), na ordenação atual.
- Nome sugerido: `contacerta-lancamentos-AAAAMMDD-HHMM.csv`.

## Exportação XLSX (FR-024)

- Uma aba "Lançamentos" com as mesmas colunas e ordem do CSV.
- `Data` como célula de data (formato `dd/mm/yyyy`); valores como números com formato
  `#,##0.00` (exibidos como `1.234,56` no Excel pt-BR); cabeçalho em negrito e congelado.
- Nome sugerido: `contacerta-lancamentos-AAAAMMDD-HHMM.xlsx`.

## Ida e volta

Um arquivo exportado pelo app (CSV ou XLSX) deve ser reimportável sem perdas: reimportar em
"acrescentar" no mesmo app resulta em 0 importados e todos duplicados (teste de contrato).
