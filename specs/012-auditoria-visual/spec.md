# Spec 012: auditoria visual completa

**Criada em**: 2026-12-09 · **Status**: concluída

**Input**: "Faça uma auditoria visual completa do app agora." Todas as telas foram percorridas no emulador, no tema
claro, no escuro e com a fonte do sistema em 1,5×.

## Corrigido

| # | Onde | Problema | Correção |
| --- | --- | --- | --- |
| 1 | Valores em todo o app | Três sinais diferentes: "– R$" no Início, "−R$" na lista e "-R$" em Contas; "+ R$" com e sem espaço | Sempre "+R$" e "−R$" (sinal de menos tipográfico, sem espaço) |
| 2 | Alertas da regra | Todos os ícones verdes, inclusive os avisos | Verde para o que é bom, âmbar para avisos e cinza para informação |
| 3 | Relatórios | "Transferido entre contas: R$ 0,00" aparecia sem transferências | A linha só aparece quando houve transferência |
| 4 | Percentuais | Uma despesa pequena aparecia como "0%" | "<0,1%" |
| 5 | Editar conta | A cor do banco da lista sugerida não aparecia marcada (não estava na paleta) | A cor atual entra na frente da paleta |
| 6 | Nova e editar conta | Campos com contorno, diferentes dos formulários de categoria e lançamento | Linhas dentro de um cartão, como os outros formulários; "Saldo inicial (R$)" |
| 7 | Metas | Campos com contorno | Um cartão por faixa, com nome e meta (%); "Voltar ao padrão (50/30/20)" |
| 8 | Extrato do banco | "Filtros (1)" e "Limpar filtros" com só o banco, e o botão não fazia nada | O banco não conta como filtro no extrato |
| 9 | Sobre | Falava em "entrar com uma conta" (a sincronização é por arquivo); texto sem hierarquia | Texto atualizado, cartão da marca com logo e versão e seções em cartões |

## Conferido sem mudança

Início, Relatórios, 50/30/20, Contas, lista, formulário, Mais, Categorias, Sincronização, Segurança, filtros,
escolha de período e calendário, nos dois temas e com a fonte ampliada.

## Sugestões, para decisão

- **Filtros**: o painel ainda tem Mês, Data inicial e Data final, que repetem o período escolhido no topo. Tirar os três
  deixaria um só lugar para o período.
- **50/30/20**: a lista "Despesas por categoria" fica solta na tela, enquanto em Relatórios as listas ficam em cartões.
