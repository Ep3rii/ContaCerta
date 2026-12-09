# Roadmap

[← Documentação](README.md)

O que falta em todas as specs, na ordem em que será feito. Atualizado a cada implementação.

## Como funciona

- As implementações seguem corridas, sem parada para aprovação entre elas.
- Cada uma roda só os testes da área alterada.
- A cada 5, uma **entrega**: verificação completa, um PR, um commit na `main` e uma versão com APK nos
  [Releases](https://github.com/Ep3rii/ContaCerta/releases).

## Situação das specs

| Spec | Situação |
| --- | --- |
| [001 Controle de finanças pessoais](../specs/001-controle-financas-pessoais/tasks.md) | Pronta; falta medir o desempenho (T165) |
| [002 Sincronização por arquivo](../specs/002-sync-arquivo-nuvem/tasks.md) | Pronta; falta confirmar no celular (Drive em segundo plano) e testar OneDrive e Dropbox |
| [003 Visual novo](../specs/003-visual-novo/tasks.md) | Concluída |
| [004 Código limpo](../specs/004-codigo-limpo/tasks.md) | Concluída |
| [005 Categorias e regra 50/30/20](../specs/005-categorias-e-regra/tasks.md) | Concluída |

## Entrega 1: categorias e telas

- [X] C2 Verificação automática das peças visuais
- [X] C3 Transferir para Poupança ou Investimento conta como Futuro
- [X] C4 Nova tela de Categorias
- [X] C5 Tela Mais em cartões
- [X] C6 Entradas e saídas por conta

## Entrega 2: todos os elementos visuais modularizados

- [X] C7 Rosca e textos da tela 50/30/20
- [X] C8 Peças: barras de título e janelas
- [X] C9 Peças: botões, campos, interruptores e linhas
- [X] C10 Peças: cartões, gráficos, textos e avisos; nenhuma tela pendente
- [X] F9 Remover o Supabase (antecipada: suas telas não precisam virar peças)

## Entrega 3: sincronização automática

- [X] F5 Casos raros ao juntar os dois lados
- [X] F6 Sincronizar sozinho
- [X] F7 Avisos de problema
- [X] F8 Trocar de arquivo ou de senha e apagar o arquivo
- [ ] T165 Medir o desempenho com 10.000 lançamentos (espera um celular conectado por USB)

## Correção urgente: lançamentos que sumiam ao sincronizar

- [X] A última ação vale também para exclusões, com um relógio que não volta atrás
- [X] Aviso antes de apagar muitos lançamentos
- [X] Recuperar lançamentos excluídos
- [X] Versão nova do arquivo, que o app antigo não grava
- [X] Saldo inicial mantido ao juntar contas

## Próxima: spec 006

Pedidos do teste entre dois aparelhos: relatórios e gráfico por período, seletores próprios, categorias de entrada e de
saída, forma de transação com parcelas e fatura do cartão, transferência sem categoria, tela de abertura e animações.

## Outras pendências

O que depende do mantenedor, a dívida técnica e o histórico de decisões estão em
[pendências, decisões e estado atual](../pendencias.md).
