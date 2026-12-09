# Plan: formas de transação, parcelas, cartão e visual próprio

- **Banco, versão 5**: migração automática só com colunas novas e opcionais. Em `lancamentos`: `forma`, `modalidade`,
  `parcelamento_id`, `parcela`, `parcelas`. Em `contas`: `dia_fechamento`, `dia_vencimento`.
- **Cartão é uma conta** do tipo novo `CARTAO_CREDITO`. A compra é uma saída nessa conta; pagar a fatura é uma transferência
  para ela. Assim a despesa conta uma vez, e não há tabela nova. `CARTAO_OUTROS` não muda.
- **Fatura é calculada** pelo dia de fechamento; nada é gravado. Pagamentos quitam as faturas da mais antiga para a mais nova.
- **Parcelas são lançamentos comuns**, criados juntos, com o mesmo `parcelamento_id`. Relatórios e regra 50/30/20 funcionam
  sem mudança.
- **Categoria da transferência**: continua gravada por dentro, como o grupo na spec 005, para manter a compatibilidade.
- **Arquivo de sincronização, formato 4**: um app antigo descartaria os campos novos ao regravar, então precisa recusá-lo.
- **Seletores**: painel inferior próprio para listas e calendário próprio para data e intervalo, com leitor de tela.
- **Animações**: tempos e curvas num só lugar do tema; desligadas nos screenshots e com "Remover animações".
- **Abertura**: tela inicial do sistema (`core-splashscreen`) seguida da logo animada.
- **Testes**: domínio antes do código (parcelas, fatura, saldo na data, agrupamento do gráfico), migração 4 → 5 com dados,
  dois aparelhos com os campos novos e screenshots.

## Riscos

| Risco | Cuidado |
| --- | --- |
| Saldo muda para quem tem lançamentos futuros (FR-004) | Aviso nas notas da versão; os futuros continuam na lista |
| Versões diferentes do app nos dois aparelhos | O formato 4 recusa a antiga e pede para atualizar |
