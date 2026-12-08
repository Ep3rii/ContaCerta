# Roadmap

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
| [002 Sincronização por arquivo](../specs/002-sync-arquivo-nuvem/tasks.md) | F2 a F4 e F9 prontas; faltam F5 a F8 |
| [003 Visual novo](../specs/003-visual-novo/tasks.md) | Concluída |
| [004 Código limpo](../specs/004-codigo-limpo/tasks.md) | Concluída |
| [005 Categorias e regra 50/30/20](../specs/005-categorias-e-regra/tasks.md) | C1 a C7 prontas; faltam C8 a C10 |

## Entrega 1: categorias e telas

- [X] C2 Verificação automática das peças visuais
- [X] C3 Transferir para Poupança ou Investimento conta como Futuro
- [X] C4 Nova tela de Categorias
- [X] C5 Tela Mais em cartões
- [X] C6 Entradas e saídas por conta

## Entrega 2: todos os elementos visuais modularizados

- [X] C7 Rosca e textos da tela 50/30/20
- [ ] C8 Peças: barras de título e janelas
- [ ] C9 Peças: botões, campos, interruptores e linhas
- [ ] C10 Peças: cartões, gráficos, textos e avisos; nenhuma tela pendente
- [X] F9 Remover o Supabase (antecipada: suas telas não precisam virar peças)

## Entrega 3: sincronização automática

- [ ] F5 Casos raros ao juntar os dois lados
- [ ] F6 Sincronizar sozinho
- [ ] F7 Avisos de problema
- [ ] F8 Trocar de arquivo ou de senha e apagar o arquivo
- [ ] T165 Medir o desempenho com 10.000 lançamentos

## Depende do mantenedor

- **F6**: confirmar no celular que o Google Drive grava o arquivo com o aparelho parado por 20 minutos.
- **T165**: um celular livre para a medição; o emulador não dá números confiáveis.
