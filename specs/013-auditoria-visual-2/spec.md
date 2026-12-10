# Spec 013: segunda auditoria visual completa

**Criada em**: 2026-12-09 · **Status**: concluída

**Input**: "Faça uma nova auditoria visual completa." Todas as telas da 1.1.0 percorridas no emulador, desta vez com
um cartão de crédito, uma compra parcelada, uma transferência, o tema escuro e o celular deitado.

## Corrigido

| # | Onde | Problema | Correção |
| --- | --- | --- | --- |
| 1 | Formulário | Escolher um cartão de crédito como conta numa saída deixava a forma em Pix | A forma passa a Crédito ao escolher o cartão |
| 2 | Formulário | Transferência e entrada podiam ficar em Crédito (a forma da compra anterior) | Crédito só aparece na saída; entrada e transferência voltam para Pix |
| 3 | Formulário | Um cartão com uma opção só ("À vista") sem nada para escolher | Com uma opção só, o cartão some |
| 4 | Início | A sigla da compra parcelada era "1/" (tirada de "1/6 • Lazer") | A sigla vem da categoria: "LA"; com duas palavras, as iniciais ("Não Classificado" → "NC") |
| 5 | Faturas | Futuras em ordem decrescente (junho, maio, abril…) logo abaixo da aberta | Futuras da mais próxima para a mais distante |
| 6 | Faturas | "Aberta" e "Futura" com o mesmo selo verde | "Futura" em cinza |

## Conferido sem mudança

Contas com o cartão, nova conta de cartão, faturas no tema escuro, Relatórios com compra no crédito e parcelas
futuras, detalhe de uma categoria, importação e formulário com o celular deitado.
