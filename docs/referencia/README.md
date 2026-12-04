# Referência: protótipo "Finanças Pessoal"

`financas-pessoal.html` é o protótipo web original (HTML único) usado como referência de cálculo da
spec 001 (SC-002). Os números "golden" dos testes de domínio são gerados a partir dele, aplicando as
divergências decididas abaixo.

## Divergências decididas (o app difere do protótipo de propósito)

| # | Situação | Protótipo | ContaCerta | Decisão |
| --- | --- | --- | --- | --- |
| D1 | Lançamento em categoria de transferência ("TRANSF ENTRADA"/"TRANSF SAIDA") com valor nas colunas **Entrada/Saída** (sem valor em "Transf.") | Fica fora de Receitas/Despesas e **também fora do Transferido**: o card soma só a coluna `transfEntrada` | Conta como transferência recebida (Entrada) ou enviada (Saída) no Transferido e no saldo da conta; continua fora de Receitas/Despesas/Resultado | Clarificação de 2026-12-04 (spec, regra T2 do data-model) |
| D2 | Categoria de transferência renomeada ou nova categoria com tipo "transferência" | Reconhece transferência só pelos nomes exatos `TRANSF ENTRADA`/`TRANSF SAIDA` | Reconhece pelo tipo da categoria | Clarificação de 2026-12-04 (FR-008) |
| D3 | Saldo atual da conta | Não existe (cards mostram só o resultado do período) | Saldo inicial + movimentos até hoje (FR-018) | Nova funcionalidade da spec |
| D4 | Período com mês escolhido e ano "Todos" | Permitido: soma o mesmo mês de todos os anos ("Março de todos os anos") | Não existe: ao escolher um mês com ano "Todos", seleciona o ano mais recente com dados (FR-006); não há números golden para essa combinação | Clarificação de 2026-12-04 (mantida após comparar com o protótipo) |
| D5 | Alerta de saldo com Receitas = 0 e Despesas > 0 | Não mostra alerta de saldo (exige receitas > 0) | Mostra "Você gastou R$ X a mais do que recebeu", com X = total de despesas | Clarificação de 2026-12-04 (alertas não entram no SC-002) |

Para conjuntos de dados sem os casos D1 e D2 (o caso comum da planilha), e fora da combinação de
período D4, todos os indicadores do app
devem coincidir ao centavo com o protótipo.

## Como o protótipo calcula (para gerar os números golden)

- `isTransf(l)`: `transfEntrada > 0 || transfSaida > 0 || categoria === "TRANSF ENTRADA" || categoria === "TRANSF SAIDA"`.
- Receitas/Despesas/Resultado: soma de `entrada`/`saida` dos lançamentos não-transferência do período.
- Transferido: soma de `transfEntrada` dos lançamentos de transferência do período.
- Quantidade: todos os lançamentos do período, inclusive transferências.
- Contas: entradas/saídas/resultado sem transferências; transferências recebidas/enviadas pelas colunas
  `transfEntrada`/`transfSaida`.
