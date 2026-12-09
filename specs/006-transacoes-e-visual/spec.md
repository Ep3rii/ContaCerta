# Feature Specification: formas de transação, parcelas, cartão e visual próprio

**Created**: 2026-12-08 · **Status**: em implementação

**Input**: pedidos feitos depois do teste entre dois aparelhos: relatórios e gráfico seguindo o período, seletores próprios,
categorias separadas por entrada e saída, forma de transação com parcelas, transferência sem categoria, tela de abertura e
animações em todas as telas e elementos. A proteção da sincronização, do mesmo pedido, foi feita antes, na spec 002.

## Clarifications

### Session 2026-12-08

- Q: Em que mês entra cada parcela? → A: Cada uma no seu mês.
- Q: Quando a compra no crédito diminui o saldo? → A: Quando a fatura é paga. O cartão tem dia de fechamento e de vencimento.
- Q: O que pode ser parcelado? → A: Crédito, boleto, Pix e débito.
- Q: Como escolher? → A: Cada forma tem as próprias opções, em botões de escolha única.
- Q: Numa compra parcelada, a pessoa digita o quê? → A: O total. O app divide e acerta os centavos na primeira parcela.

## Formas e opções

| Forma | Opções |
| --- | --- |
| Crédito | À vista ou parcelado, e qual cartão |
| Débito | Na hora, automático ou parcelado |
| Pix | Na hora, agendado ou parcelado |
| Boleto | Único ou carnê (parcelado) |

## User Scenarios & Testing

### US1 - Relatórios seguem o período (P1)

1. **Given** qualquer período, **Then** as barras dependem da duração: até 14 dias, por dia; até 3 meses, por semana; até 2
   anos, por mês; acima disso, por ano. Assim Semana sai por dia, Mês por semana e Ano por mês.
2. **Given** Todo o período, **Then** a duração vai do primeiro ao último lançamento, e o gráfico mostra essas datas.
3. **Given** qualquer período, **Then** totais, ranking e gráfico mostram os mesmos lançamentos.

### US2 - Forma de transação e parcelas (P1)

1. **Given** uma saída, **When** a pessoa escolhe a forma, **Then** aparecem só as opções daquela forma.
2. **Given** R$ 100,00 em 3 vezes, **Then** são criadas parcelas de R$ 33,34, R$ 33,33 e R$ 33,33, uma por mês, com
   "1/3", "2/3" e "3/3".
3. **Given** uma compra em 31 de janeiro, **Then** a parcela de fevereiro cai no último dia do mês.
4. **Given** uma parcela, **When** a pessoa edita ou exclui, **Then** escolhe entre só esta, esta e as próximas ou todas.
5. **Given** parcelas com data futura, **Then** elas não mudam o saldo de hoje.
6. **Given** um lançamento antigo, **Then** a forma aparece como "Não informada" e nada mais muda.

### US3 - Cartão de crédito com fatura (P1)

1. **Given** um cartão que fecha dia 5 e vence dia 12, **When** há uma compra no dia 5, **Then** ela entra na fatura
   seguinte; no dia 4, na atual.
2. **Given** uma compra no crédito, **Then** ela conta como despesa no mês da compra ou da parcela, e o saldo total não muda.
3. **Given** uma fatura, **When** a pessoa toca em **Pagar fatura** e escolhe a conta, **Then** o saldo da conta diminui, e o
   pagamento não conta como despesa outra vez.
4. **Given** um pagamento parcial, **Then** a fatura mostra quanto falta.

### US4 - Categorias de entrada e de saída (P2)

1. **Given** a tela Categorias, **Then** há duas listas, Entradas e Saídas, e cada categoria nova pertence a uma delas.
2. **Given** uma categoria antiga que vale para as duas, **Then** aparece nas duas até ser editada.

### US5 - Transferência sem categoria (P2)

1. **Given** uma transferência, **Then** a tela pede só valor, conta de saída, conta de entrada, forma, data e descrição
   opcional.
2. **Given** transferências antigas, **Then** continuam iguais, sem mostrar categoria.

### US6 - Visual próprio (P2)

1. **Given** qualquer lista, calendário ou intervalo, **Then** o seletor é uma peça do ContaCerta, e não a do Material.
2. **Given** o app aberto do zero, **Then** a logo aparece animada e dá lugar ao Início, ou ao desbloqueio, se ligado.
3. **Given** "Remover animações" ligado no Android, **Then** nada se move.

## Edge Cases

- Quem já lança a fatura como saída na categoria Cartão de Crédito continua podendo. Se a conta tiver um cartão cadastrado,
  o app avisa que isso conta a despesa duas vezes.
- Repetição mensal e parcelamento não se combinam.
- O seletor de arquivos e a biometria são do Android e não podem ser trocados.

## Requirements

- **FR-001**: O gráfico, os totais e o ranking de Relatórios MUST usar o período escolhido.
- **FR-002**: Toda saída e transferência nova MUST ter uma forma, já preenchida com a última usada.
- **FR-003**: A soma das parcelas MUST ser igual ao total digitado. São aceitas de 2 a 72 parcelas.
- **FR-004**: O saldo atual MUST NOT incluir lançamentos com data futura.
- **FR-005**: O saldo total MUST NOT somar cartões de crédito; a dívida aparece separada, por fatura.
- **FR-006**: Atualizar o app MUST manter todos os dados e totais, exceto pelo FR-004. Backups, planilhas e arquivos de
  sincronização antigos MUST continuar abrindo.
- **FR-007**: Forma, parcela e cartão MUST entrar no backup, na sincronização e na planilha exportada.
- **FR-008**: As telas MUST NOT usar seletores do Material.
- **FR-009**: Animações MUST durar até 300 ms, respeitar "Remover animações" e não atrasar toques.
- **FR-010**: A abertura MUST durar no máximo 1 segundo e não aparecer ao voltar para o app.

## Success Criteria

- **SC-001**: Registrar uma saída à vista não exige nenhum toque a mais que hoje.
- **SC-002**: Nos testes de migração, nenhum lançamento se perde e os totais de antes e depois são iguais.
- **SC-003**: Pagar uma fatura leva até 3 toques a partir da tela Contas.
