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
| [002 Sincronização por arquivo](../specs/002-sync-arquivo-nuvem/tasks.md) | F2 a F4 e F9 prontas; faltam F5 a F8 |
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

- [ ] F5 Casos raros ao juntar os dois lados
- [ ] F6 Sincronizar sozinho
- [ ] F7 Avisos de problema
- [ ] F8 Trocar de arquivo ou de senha e apagar o arquivo
- [ ] T165 Medir o desempenho com 10.000 lançamentos

## Depende do mantenedor

- **F6**: confirmar no celular que o Google Drive grava o arquivo com o aparelho parado por 20 minutos.
- **T165**: um celular livre para a medição; o emulador não dá números confiáveis.

## Outras pendências

- **Licença**: escolher uma para o projeto.
- **Lançamento com entrada e saída juntas** (só vem de planilhas): hoje não pode ser editado. Decidir entre documentar a
  exceção ou oferecer "Separar em dois lançamentos".
- **Testes com pessoas** (spec 001, SC-001 e SC-008): registrar um lançamento em até 15 segundos e importar a planilha sem
  ajuda.
- **Dependabot**: o [#18](https://github.com/Ep3rii/ContaCerta/pull/18) (Kotlin 2.5) espera uma versão compatível do Hilt;
  o [#19](https://github.com/Ep3rii/ContaCerta/pull/19) (Apache POI 6) exige testar `.xls` no Android 8.
- **Dívida técnica**: trocar APIs depreciadas do Compose e dos testes, e os recursos incompatíveis com o Gradle 10.
