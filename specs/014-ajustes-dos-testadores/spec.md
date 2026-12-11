# Spec 014: ajustes pedidos pelos testadores

**Criada em**: 2026-12-10 · **Status**: em andamento

**Input**: observações de amigos que testaram o app:

1. "As entradas não têm prazo: se for o valor de um contrato de 6 meses ou 1 ano e eu colocar para repetir, ele passa
   desse prazo."
2. "A home deve mostrar o resumo mensal, mas também deve ser possível alterar os meses e anos."
3. "A área de relatórios é rasa demais, com pouca informação, e falta exportar um relatório completo."
4. "Em Mais → Exportar lançamentos, ao voltar o app fecha e trava." (corrigido na v1.3.1: gesto de voltar com menu
   aberto; ver pendências)

Escolhas do mantenedor (2026-12-10): relatório exportado em **PDF e planilha .xlsx**; a aba Relatórios ganha
**comparação com o período anterior, receitas e contas, maiores gastos e médias, e compromissos futuros**.

## US1: repetir por um prazo (P1)

Quem marca "Repetir todo mês" escolhe também **até quando**: sem fim (como hoje) ou por um número de meses (por
exemplo 6 ou 12, contando o mês do lançamento). Ao chegar no último mês, a repetição para sozinha.

- **Cenário 1**: salário de contrato em 10/01, repetir por 6 meses → existem lançamentos em jan, fev, mar, abr, mai e
  jun; em julho nada é criado.
- **Cenário 2**: editar o lançamento mais recente da série e trocar "6 meses" por "sem fim" → a série continua.
- **Cenário 3**: transferência que repete por 12 meses → os dois lados param juntos.
- **Cenário 4**: o prazo chega aos outros aparelhos pela sincronização; um app antigo pede atualização em vez de
  apagar o prazo ao regravar o arquivo.

## US2: escolher o mês no Início (P1)

O Início continua abrindo no mês atual, mas o cabeçalho ganha setas para ir aos meses anteriores e seguintes, e
tocar no nome do mês abre a escolha de mês e ano. Receitas do mês, despesas do mês e a regra 50/30/20 seguem o mês
escolhido. O saldo total continua sendo o de hoje. Fora do mês atual aparece "Voltar para o mês atual".

## US3: relatórios mais completos (P1)

Para o período escolhido, a aba Relatórios passa a mostrar, além do que já mostra:

| Bloco | O que mostra |
| --- | --- |
| Comparação | Receitas, despesas e saldo do período anterior do mesmo tamanho, com a variação em % (sobe/desce) |
| Receitas por categoria | De onde veio o dinheiro, da maior para a menor |
| Despesas por conta | Por qual conta ou cartão o dinheiro saiu |
| Regra 50/30/20 do período | Quanto foi para cada faixa, em % da renda do período |
| Maiores gastos | Os 5 maiores lançamentos de saída, com data, descrição e categoria |
| Médias | Gasto médio por dia e por lançamento |
| Compromissos futuros | Parcelas e repetições que ainda vão vencer nos próximos 6 meses, com o total de cada mês |

Em "Todo o período" não há período anterior: a comparação não aparece.

## US4: exportar o relatório completo (P1)

Um botão "Exportar relatório" na aba Relatórios gera, para o período escolhido:

- **PDF**: título com o período e a data de geração, todos os blocos da US3 em tabelas e a lista de lançamentos do
  período. Páginas A4, com número de página.
- **Planilha .xlsx**: uma aba por bloco (Resumo, Categorias, Contas, Formas, Maiores gastos, Compromissos,
  Lançamentos).

Como na exportação de lançamentos, a pessoa escolhe entre salvar em arquivo ou compartilhar.

## Requirements

- **FR-001**: Uma repetição com prazo MUST parar no último mês do prazo, também para meses em que o app não foi
  aberto, e nos dois lados de uma transferência.
- **FR-002**: O prazo MUST ir no banco (migração sem perda), no backup e no arquivo de sincronização (formato 6).
- **FR-003**: O mês escolhido no Início MUST valer só para o Início; os relatórios e a lista continuam com o período
  deles.
- **FR-004**: Os novos blocos dos relatórios MUST ser calculados no módulo `domain`, com testes, a partir dos
  lançamentos do período.
- **FR-005**: Compromissos futuros MUST incluir lançamentos já criados com data futura (parcelas) e as próximas
  ocorrências de repetições ativas, respeitando o prazo da US1.
- **FR-006**: O PDF e a planilha MUST ter os mesmos números que a tela.
- **FR-007**: As peças visuais novas ficam em `ui/components`, uma por arquivo.

## Success Criteria

- **SC-001**: Uma repetição de 6 meses gera exatamente 6 lançamentos, mesmo com o app fechado por um ano.
- **SC-002**: Do Início, chegar ao resumo de um mês de outro ano em até 3 toques.
- **SC-003**: O relatório exportado de um mês com 300 lançamentos fica pronto em até 3 segundos no emulador.
