# Início e relatórios

[← Todos os guias](README.md)

<img src="../imagens/relatorios.png" width="260" alt="Tela: Relatórios">

> Fica na aba **Relatórios**. O **Início** mostra o saldo total das contas ativas, o resumo de um mês (receitas,
> despesas e regra 50/30/20) e os três últimos lançamentos. **Ver todas** abre a aba **Lançamentos**, e o menu no topo
> abre a tela **Mais**. A aba Relatórios tem duas vistas, **Visão geral** e **Regra 50/30/20**, na faixa logo abaixo do
> período.

## Mês no Início

O Início é o retrato de agora: o saldo de hoje e, logo abaixo, as receitas, as despesas e a regra 50/30/20 do mês
atual. Ele não tem seletor de mês. Para ver outro mês, use as abas **Lançamentos** ou **Relatórios**. **Ver todas** e
**Ver detalhes** abrem essas abas no mês atual.

Guia da User Story 2 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md).

## Período global

Em **Relatórios**, escolha **Semana** (domingo a sábado), **Mês**, **Ano**, **Tudo** ou **Personalizado** e use as setas para avançar ou voltar. Tocar no nome do
período abre os dois seletores que também aparecem em outras telas: **Mês** (Todos, Janeiro…Dezembro) e
**Ano** (Todos e os anos que têm lançamentos). O período escolhido vale para todas as telas, o Início incluído
(FR-006). Ao abrir o app de novo, ele volta para o mês atual.

### Datas personalizadas

**Personalizado** abre a escolha das datas:

- **De** e **Até** ficam no topo. O campo em destaque recebe o próximo toque no calendário: depois do primeiro dia, o
  destaque passa sozinho para o Até. Para corrigir só uma das datas, toque no campo dela e depois no dia.
- **Atalhos**: Últimos 7 dias, Últimos 30 dias, Mês passado, Últimos 3 meses e Este ano preenchem as duas datas.
- Para um dia só, toque no mesmo dia duas vezes.
- **Aplicar** mostra o período escolhido ("Aplicar 05/12 a 20/12") e só fica ativo com as duas datas.
- Tocar no nome do mês do calendário troca o ano. Hoje aparece em negrito.

- Combinações possíveis: mês + ano ("Março de 2026"), todos os meses de um ano ("Todos os meses de
  2026") e tudo ("Todo o período").
- Não existe "Março de todos os anos": se você escolher um mês com o ano em "Todos", o app seleciona o ano
  mais recente que tem lançamentos (ou o ano atual, se ainda não houver nenhum). Mudar o ano para "Todos"
  volta o mês para "Todos". Isso difere do protótipo de propósito (divergência D4 em
  [docs/referencia](../referencia/README.md)).

## Indicadores

| Indicador | Como é calculado (FR-007) |
| --- | --- |
| Receitas | Soma das entradas que não são transferência |
| Despesas | Soma das saídas que não são transferência |
| Sobrou ou Faltou | Receitas − Despesas; verde se ≥ 0, vermelho se < 0 |
| Transferido | Valor recebido em transferências entre suas contas; fica fora do resultado |
| Lançamentos | Quantidade de registros no período (cada lado de uma transferência conta 1, como na planilha) |

Lançamentos com **data futura** dentro do período entram em todos os totais (marcados como "futuro" na
lista). Um lançamento em categoria de transferência com valor na coluna Entrada conta como transferência
recebida (divergência D1).

## Gráficos

- **Receitas × despesas**: segue o período escolhido. Até 14 dias, uma barra por dia; até 3 meses, por semana; até 2
  anos, por mês; acima disso, por ano. Assim a semana sai por dia, o mês por semana e o ano por mês. Em "Todo o período",
  o gráfico vai do primeiro ao último lançamento. Transferências não entram (spec 006).
- **Despesas por forma de transação**: quanto saiu no Pix, no débito, no crédito e no boleto; as antigas, sem forma,
  aparecem como "Não informada".
- **Despesas por categoria**: as 7 maiores categorias e o restante somado em "Outras", com percentual (até
  uma casa decimal), valor e barra proporcional à maior. Tocar numa categoria abre o detalhe dela.

Sem lançamentos no período, a tela explica que não há nada para mostrar; sem despesas, os gráficos de
categoria mostram "Nenhuma despesa registrada neste período" (US2-5). Leitores de tela (TalkBack) leem os
gráficos como texto: cada barra com as datas, as receitas e as despesas, cada categoria com percentual e valor.

## Relatório completo

A aba é dividida em três blocos com título (spec 017): **Visão geral** (totais, exportar, comparação e gráfico),
**Para onde foi** (categorias, maiores gastos, contas, formas, receitas, médias e regra) e **Próximos meses**
(compromissos). Além dos gráficos, ela mostra (spec 014):

| Bloco | O que mostra |
| --- | --- |
| Comparação com o período anterior | Receitas, despesas e saldo do período de mesmo tamanho logo antes, com a variação em %. Não aparece em "Todo o período" |
| De onde veio o dinheiro | Receitas por categoria |
| Por onde o dinheiro saiu | Despesas por conta ou cartão |
| Regra 50/30/20 do período | Quanto foi para cada faixa, em % da renda do período |
| Maiores gastos | Os 5 maiores lançamentos de saída |
| Médias | Gasto médio por dia (num mês em andamento, só os dias que já passaram) e valor médio de cada gasto |
| Compromissos dos próximos 6 meses | Parcelas, lançamentos com data futura e as repetições (já criadas desde a spec 021), respeitando o prazo delas |

**Exportar relatório** gera tudo isso num arquivo, para o período escolhido: **PDF** (A4, pronto para ler, imprimir ou
mandar) ou **Planilha** (.xlsx, uma aba por bloco e mais uma com os lançamentos do período). Escolha **Salvar em
arquivo** ou **Compartilhar**. Os números são os mesmos da tela.

## Conferência com a planilha

Para dados sem os casos de divergência listados em [docs/referencia](../referencia/README.md), os
números coincidem ao centavo com o protótipo "Finanças Pessoal". Isso é verificado automaticamente pelo
teste `PrototipoGoldenTest`, com números gerados pelo próprio protótipo (`scripts/gerar-golden.mjs`).

## Para desenvolvedores

- Regras: `domain/.../calc/Periodo.kt` (P1), `ResumoPeriodo.kt` (R1), `{GraficoMensal,RankingCategorias}.kt` (R2, R3),
  `domain/.../format/PercentualBr.kt`.
- Agregações em SQL: `data/.../db/dao/ResumoDao.kt` e `data/.../repo/ResumoRepositoryImpl.kt`
  (research R11); o teste `ResumoDaoTest` garante que o SQL dá os mesmos números que o domínio.
- Período global: `app/.../ui/periodo/ControlePeriodo.kt` (preferências do aparelho, nunca sincronizado).
