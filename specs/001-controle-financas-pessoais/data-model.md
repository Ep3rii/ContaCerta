# Data Model: Controle de Finanças Pessoais (ContaCerta v1)

**Fase 1 do plano.** Modelo lógico compartilhado pelo domínio (`:domain`), pelo banco local (Room) e
pela nuvem ([contracts/supabase-schema.sql](contracts/supabase-schema.sql)). Requisitos citados por id
da [spec](spec.md).

## Convenções

| Item | Regra |
| --- | --- |
| Identificador | `id` UUID v4 gerado no aparelho (texto no Room, `uuid` no PostgreSQL) |
| Dinheiro | `Long` em centavos, sempre ≥ 0 nos campos de valor; `saldo_inicial` pode ser negativo |
| Data do lançamento | `LocalDate`; Room: `epochDay` (`Int`); nuvem: `date` |
| Instantes | `updated_at`, `created_at`, `deleted_at`: epoch ms (`Long`) / `timestamptz` |
| Nome normalizado | `nome_norm` = minúsculas, sem acentos (NFD sem marcas), espaços nas pontas removidos e internos colapsados |
| Campos de sincronização | Em toda entidade sincronizável: `created_at`, `updated_at`, `deleted_at` (tombstone), `device_id` do último editor; localmente também `dirty: Boolean` e `server_revision: Long?` |
| Exclusão | Sempre lógica (`deleted_at`) para entidades sincronizáveis; consultas filtram `deleted_at IS NULL` |

## Entidades sincronizáveis

### Conta

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | UUID | PK |
| nome | String(1–60) | obrigatório |
| nome_norm | String | único por usuário entre não excluídas (FR-030a) |
| tipo | enum `CORRENTE, POUPANCA, INVESTIMENTO, CARTEIRA, CARTAO_OUTROS` | FR-013 |
| saldo_inicial | Long (centavos) | padrão 0; pode ser negativo |
| cor | Int (ARGB) | paleta pré-definida |
| icone | String (chave do ícone) | conjunto fixo do app |
| arquivada | Boolean | arquivada some dos formulários, mantém histórico (US5-2) |
| ordem | Int | ordenação manual |

### Grupo

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | UUID | PK |
| nome / nome_norm | String(1–40) | único por usuário (FR-030a) |
| faixa | enum `NECESSIDADES, DESEJOS, FUTURO, NENHUMA` | FR-015; padrões: Necessidades→NECESSIDADES, Dívida→NECESSIDADES, Desejos→DESEJOS, Futuro financeiro→FUTURO, demais→NENHUMA |
| arquivado | Boolean | FR-016 |
| ordem | Int | |

### Categoria

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | UUID | PK |
| nome / nome_norm | String(1–60) | único por usuário (FR-030a) |
| tipo | enum `RECEITA, DESPESA, TRANSFERENCIA, AMBOS` | filtra o formulário (FR-014a); tipos da lista sugerida em FR-017 |
| grupo_padrao_id | UUID? → Grupo | pré-seleciona o grupo (US5-4) |
| arquivada | Boolean | |
| ordem | Int | |

### Subcategoria

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | UUID | PK |
| categoria_id | UUID → Categoria | obrigatório |
| nome / nome_norm | String(1–60) | único por categoria (FR-030a) |
| arquivada | Boolean | |

### Lançamento

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | UUID | PK |
| data | LocalDate | obrigatória (FR-002); pode ser futura |
| tipo | enum `ENTRADA, SAIDA, TRANSFERENCIA, MISTO` | derivado na gravação (regra L1); `MISTO` só por importação |
| conta_id | UUID → Conta | obrigatório; conta ativa ao criar/editar pelo formulário |
| conta_vinculada_id | UUID? → Conta | obrigatório em transferências criadas no app; ≠ `conta_id` |
| descricao | String(1–140) | obrigatória (FR-002) |
| descricao_norm | String | busca sem acentos (FR-010) |
| categoria_id | UUID → Categoria | obrigatória |
| subcategoria_id | UUID? → Subcategoria | deve pertencer à categoria |
| grupo_id | UUID → Grupo | obrigatório |
| entrada | Long ≥ 0 | |
| saida | Long ≥ 0 | |
| transf_entrada | Long ≥ 0 | |
| transf_saida | Long ≥ 0 | |
| observacao | String(0–500)? | opcional |
| origem | enum `MANUAL, IMPORTACAO` | sem `EXEMPLO` (FR-026) |
| importacao_id | UUID? | importação que criou o registro (FR-023a); não é FK na nuvem |
| transferencia_id | UUID? | liga os dois lados de uma transferência criada no app (FR-001a) |
| repetir_dia | Int? | dia (1–31) da repetição mensal, só no lançamento mais recente da série (spec 003, FR-011) |
| eh_transferencia | Boolean | materializado na gravação pela regra T1 (research R11) |
| dedupe_key | String | hash da regra de duplicidade (regra I3) |

Validações do formulário: data obrigatória; descrição 1–140; exatamente um valor > 0 conforme o tipo
(Entrada → `entrada`, Saída → `saida`, Transferência → par de `transf_saida`/`transf_entrada`); conta
ativa; categoria compatível com o tipo (FR-014a); valor ≤ 99.999.999.999 centavos.

### Configurações sincronizadas (`config_usuario`, uma linha por usuário)

| Campo | Tipo | Regras |
| --- | --- | --- |
| meta_necessidades_pct | Int | padrão 50 |
| meta_desejos_pct | Int | padrão 30 |
| meta_futuro_pct | Int | padrão 20; soma das três = 100 (US6-5) |
| updated_at, device_id | | LWW como as demais |

## Dados locais (não sincronizados)

| Entidade | Campos | Observação |
| --- | --- | --- |
| Importacao | id, nome_arquivo, iniciada_em, modo (`ACRESCENTAR`, `SUBSTITUIR`), abas_lidas, abas_ignoradas, importados, duplicados, sem_data, sem_valor, contas_criadas[], categorias_criadas[], subcategorias_criadas[], grupos_criados[], desfeita | só a última `ACRESCENTAR` não desfeita pode ser desfeita (FR-023a) |
| Sessão | tokens do Supabase | arquivo cifrado com chave do Keystore |

Nenhum dado local é sincronizado (FR-029). "Apagar todos os dados deste aparelho" (FR-035a) apaga o
banco, as preferências (exceto `Preferências.device_id`) e a sessão.

### Preferências (DataStore, por aparelho)

| Campo | Tipo | Regras |
| --- | --- | --- |
| periodo_mes | Int | 0 = todos, 1–12; combinação válida pela regra P1 |
| periodo_ano | Int | 0 = todos ou ano com dados; mês ≠ 0 exige ano ≠ 0 (P1) |
| periodo_inicio | Data ou vazio | Primeiro dia da semana ou das datas escolhidas (spec 003); vazio nos outros períodos |
| periodo_fim | Data ou vazio | Último dia das datas escolhidas (spec 003); vazio nos outros períodos |
| tema | enum `SISTEMA, CLARO, ESCURO` | padrão `SISTEMA` |
| bloqueio_ativo | Boolean | padrão `false` |
| tempo_bloqueio_s | Int | um de 0, 30, 60, 300, 900; padrão 60 (FR-033) |
| ocultar_valores | Boolean | padrão `false` (FR-034) |
| device_id | UUID | gerado na instalação; nunca muda |
| primeira_abertura_concluida | Boolean | padrão `false` |

### SyncCursor (Room, local)

| Campo | Tipo | Regras |
| --- | --- | --- |
| tabela | String | PK; uma das 6 tabelas sincronizáveis |
| ultima_revision | Long | ≥ 0; maior `revision` já aplicada |

### SyncLog (Room, local)

| Campo | Tipo | Regras |
| --- | --- | --- |
| id | Long | PK autoincremento |
| instante | Long (epoch ms) | obrigatório |
| resultado | enum `SUCESSO, ERRO` | obrigatório |
| codigo_erro | String? | só código técnico; nunca descrição, valores, nomes ou e-mail (FR-036) |

Retenção: no máximo 50 linhas; as mais antigas são apagadas a cada gravação.

## Relacionamentos

```text
Grupo 1 ──< Categoria (grupo_padrao_id, opcional)
Categoria 1 ──< Subcategoria
Conta 1 ──< Lançamento (conta_id)
Conta 1 ──< Lançamento (conta_vinculada_id, opcional)
Categoria 1 ──< Lançamento ; Subcategoria 1 ──< Lançamento (opcional) ; Grupo 1 ──< Lançamento
Lançamento ── Lançamento (par por transferencia_id, 0 ou 1 par)
Importacao 1 ──< Lançamento (importacao_id, somente local para desfazer)
```

## Regras de domínio (em `:domain`, com testes antes da implementação)

**L1 — Tipo derivado**: `TRANSFERENCIA` se `eh_transferencia`; senão `ENTRADA` se só `entrada > 0`;
`SAIDA` se só `saida > 0`; `MISTO` se ambos > 0 (somente importação, edge case 1).

**T1 — É transferência (FR-008)**: verdadeiro se `transf_entrada > 0` ou `transf_saida > 0` ou a
categoria tem tipo `TRANSFERENCIA` (as categorias sugeridas "TRANSF ENTRADA"/"TRANSF SAIDA" têm esse
tipo). Transferências ficam fora de Receitas, Despesas, Resultado, gráficos de categoria, 50/30/20 e
totais do filtro.

**T2 — Valores de transferência** (decidido na clarificação de 2026-12-04): para todo lançamento em
que T1 vale, recebido = `transf_entrada` + `entrada` e enviado = `transf_saida` + `saida`. Assim, um
lançamento em categoria do tipo transferência com valor nas colunas Entrada/Saída conta no Transferido e
no saldo da conta, e nenhum valor de transferência entra em Receitas, Despesas ou Resultado. O protótipo
diverge neste ponto (ignora Entrada/Saída de categorias de transferência no Transferido); a divergência
D1 está registrada em `docs/referencia/README.md` e os golden tests (research R12) usam a regra acima.

**P1 — Período (FR-006)**: combinações válidas `(mês, ano)`, `(todos, ano)`, `(todos, todos)`; escolher
mês com ano "todos" seleciona o ano mais recente com dados (ou o atual); ano → "todos" zera o mês.

**R1 — Resumo do período (FR-007)**: sobre lançamentos não excluídos no período, **incluindo datas
futuras**: Receitas = Σ`entrada` (não transferência); Despesas = Σ`saida` (não transferência);
Resultado = Receitas − Despesas; Transferido = Σ recebido (T2) das transferências; Quantidade = número
de lançamentos (cada lado de uma transferência conta como 1 — igual à planilha).

**R2 — Gráfico mensal (FR-009)**: 12 meses do ano selecionado ou, com "todos os anos", do ano mais
recente com dados; sem transferências.

**R3 — Categorias**: rosca = 7 maiores categorias de despesa + "Outras"; ranking = 8 maiores; empate
ordenado por nome. Detalhe por subcategoria com "Sem subcategoria" (FR-021).

**S1 — Saldo atual da conta (FR-018)**: `saldo_inicial + Σentrada − Σsaida + Σrecebido − Σenviado`
para lançamentos com `data ≤ hoje`.

**C1 — Por conta e período (FR-018)**: entradas, saídas, recebidas, enviadas, resultado e quantidade.

**M1 — Regra 50/30/20 (FR-019)**: base = Receitas do período; realizado por faixa = Σ`saida` de
lançamentos não-transferência cujo grupo tem a faixa; percentual = realizado / Receitas;
Necessidades/Desejos atingem quando ≤ meta; Futuro quando ≥ meta. Receitas = 0 → estado "Sem
receitas no período para calcular a regra".

**A1 — Alertas (FR-020)**: na ordem: (a) se Despesas > Receitas, "gastou a mais do que recebeu" com a
diferença (inclusive com Receitas = 0, quando a diferença é o total de despesas); senão, se Receitas > 0,
"sobraram" com o Resultado; (b) maior categoria de despesa e seu percentual sobre as despesas;
(c) Futuro abaixo da meta e (d) Necessidades acima da meta, ambos só quando Receitas > 0; (e) se nenhum,
mensagem neutra. O caso (a) com Receitas = 0 diverge do protótipo (D5 em `docs/referencia/README.md`).

**F1 — Filtro (FR-010–012)**: texto sobre `descricao_norm`; conta, categoria, grupo, mês, data
inicial/final combinados com AND e com o período global; rodapé com quantidade, Σentrada, Σsaida e
saldo, todos sem transferências. Ordenação por data (padrão desc), entrada ou saída; repetir inverte.

**I1 — Importação: abas e colunas (FR-022)**: aba válida se a 1ª linha contém "Data" e "Descrição"
(comparação normalizada); colunas por nome normalizado (ver
[contracts/file-formats.md](contracts/file-formats.md)); padrões: conta = nome da aba, categoria =
"Não Classificado", grupo = "A classificar".

**I2 — Importação: linhas**: ignora sem data válida ou sem nenhum valor; valores negativos viram
absolutos; cria contas/categorias/subcategorias/grupos inexistentes (por `nome_norm`); novas
categorias recebem tipo `AMBOS`, exceto nomes "TRANSF ENTRADA"/"TRANSF SAIDA" (`TRANSFERENCIA`).

**I3 — Duplicidade (US4-5)**: chave = data + conta (`nome_norm`) + `descricao_norm` + os quatro valores.
No modo acrescentar, linhas com chave já existente (no banco ou antes no mesmo arquivo) são ignoradas e
contadas.

**I4 — Aplicação atômica**: a importação monta um plano completo em memória/tabela temporária, mostra o
resumo (FR-023) e só grava após confirmação, em uma transação; cancelar ou falhar não altera nada
(US4-8).

**U1 — Mescla de cadastros (FR-030a)**: ao detectar `nome_norm` igual (sincronização, restauração em
modo mesclar ou importação), o registro existente vence; referências do registro novo são
reapontadas e ele é descartado.

## Transições de estado

```text
Lançamento:  (novo) → ativo ──editar──▶ ativo
                       └─excluir─▶ excluído (deleted_at) ──desfazer (≥ 5 s)─▶ ativo
                         (se o tombstone já foi enviado à nuvem, desfazer recria com novo id)
             Transferência: os dois lados mudam juntos em todas as transições.

Cadastro (conta/categoria/subcategoria/grupo):
             ativo ⇄ arquivado ; ativo/arquivado ──excluir (com destino p/ lançamentos, FR-016)─▶ excluído

Registro sincronizável (local):
             dirty=true (pendente) ──push ok─▶ dirty=false (sincronizado)
                                  └─push rejeitado por LWW─▶ substituído no pull
                                  └─conflito de nome─▶ mesclado (U1) e removido localmente

Importação:  planejada → confirmada (gravada) → [desfeita]   |  planejada → cancelada (nada gravado)

Sessão nuvem: sem conta → entrando (código enviado) → logado ──sair──▶ sem conta (manter/apagar dados)
                                                     └─sessão expirada─▶ logado com erro (pede login)
```

## Volume

Até ~100.000 lançamentos e algumas centenas de cadastros por usuário; arquivo de importação de até
~50.000+ linhas processado em streaming.
