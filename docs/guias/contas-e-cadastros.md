# Contas e categorias

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/contas.png" width="260" alt="Tela: Aba Contas">

Guia da User Story 5 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md): cadastrar suas
próprias contas, categorias e subcategorias e acompanhar cada conta no período.

## Começo

Na primeira abertura, escolha **Usar lista sugerida** (você marca quais dos 10 bancos mais usados no Brasil usa, e
entram 5 categorias de saída e 5 de entrada, todas editáveis) ou **Começar vazio** (US5-1). Nenhum lançamento de
exemplo é criado.

## Aba Contas

No topo, o **saldo total** das contas ativas. Abaixo, uma linha por conta, com o tipo e o **saldo atual**: saldo
inicial + entradas − saídas + transferências recebidas − enviadas de **todo o histórico até hoje** (FR-018).
Lançamentos com data futura ficam de fora.

- Tocar numa conta abre o **extrato dela**: a lista de lançamentos filtrada pela conta, com o nome no título, o período
  como em Relatórios e, no topo, o saldo atual (no cartão de crédito, o valor em aberto) com as entradas, saídas e o
  resultado do período (US5-6, spec 007). As linhas não repetem o nome do banco, e "Limpar filtros" mantém o extrato. O lápis abre a edição. Contas arquivadas ficam em **Arquivadas (n)**.
- **Transferir entre contas** abre uma nova transferência.
- **Entradas e saídas por conta** mostra o período escolhido (US5-5).
- **Sincronização na nuvem**: o interruptor liga (abre a tela para escolher o arquivo e a senha) ou desliga;
  **Atualizar agora** junta as novidades do arquivo e grava as deste aparelho. Ainda não é automático.

### Entradas e saídas por conta

Usa o mesmo período global das outras telas, com os botões Semana, Mês, Ano, Tudo e Personalizado. O primeiro cartão
soma todas as contas; os outros são de cada uma. As contas sem movimento no período ficam juntas no fim.

| Valor | Como é calculado (FR-018) |
| --- | --- |
| Entradas e Saídas | Do período, sem transferências. Lançamentos futuros dentro do período entram. |
| Transf. recebidas e enviadas | Do período, quando houver. Em categorias de transferência, valores nas colunas Entrada/Saída também contam aqui (regra T2). |
| Resultado | Entradas − Saídas do período. |
| Lançamentos no período | Quantidade de lançamentos no período. |

## Contas

Toque no **+** do topo (ou no lápis de uma conta) para definir:

- **Nome** (até 60 caracteres, sem repetir: "Itaú" e "ITAU" são o mesmo nome);
- **Tipo**: conta corrente, poupança, investimento, carteira, cartão/outros ou **cartão de crédito**. O cartão de
  crédito pede os dias em que a fatura fecha e vence; as compras no crédito vão para ele e ficam fora do saldo total,
  que só muda quando a fatura é paga. Tocar no cartão, em **Contas**, abre as **faturas**: cada uma mostra quando fecha e
  vence, o total, o que foi pago e as compras. Uma compra no dia do fechamento já vai para a fatura seguinte. **Pagar
  fatura** transfere o valor, inteiro ou só uma parte, da conta escolhida para o cartão; os pagamentos quitam primeiro
  as faturas mais antigas;
- **Saldo inicial**, que pode ser negativo (ex.: `-150,00`);
- **Cor** e **ícone** do card.

**Reordenar**: com duas ou mais contas ativas, toque no ícone de setas ao lado do **+**. Arraste cada
conta pela alça ou use as setas de subir e descer e toque em **Concluir**; **Cancelar** e o botão voltar
descartam a mudança. A ordem vale em todo o app (a primeira conta vem escolhida em novos lançamentos) e é
sincronizada.

**Arquivar** tira a conta dos formulários de lançamento, mas mantém o histórico e os totais (US5-2). Renomear
vale em todas as telas imediatamente, inclusive nos lançamentos antigos.

## Categorias e subcategorias

Em **Mais → Categorias**, as abas Saídas, Entradas e Transferências. As saídas aparecem separadas pela faixa da
regra 50/30/20, e as arquivadas ficam no fim. Tocar numa categoria abre a página dela:

- **Tipo** da categoria: Saída ou Entrada. Categorias antigas de "Entrada e saída" ou de transferência mantêm o tipo
  até você trocar, e as de "Entrada e saída" aparecem nas duas abas. O formulário de lançamento mostra só as
  compatíveis com o tipo escolhido (FR-014a). Mudar uma categoria para "Transferência" (ou
  deixar de ser) recalcula na hora quais lançamentos dela contam como transferência.
- **Regra 50/30/20** (categorias de despesa): Necessidades, Desejos, Futuro, Fora da regra ou **Escolher em cada
  transação**. Novas saídas já vêm com essa opção, que pode ser trocada. Mudar a categoria não altera o que já foi lançado.
- **Subcategorias**: dentro de cada categoria; o nome não se repete dentro da mesma categoria.

## Excluir com destino

Excluir uma conta, categoria ou subcategoria **sem lançamentos** só pede confirmação. Se houver
lançamentos, o app mostra quantos são e pede um **destino** para eles (FR-016, US5-3):

| Cadastro | O que acontece |
| --- | --- |
| Conta | Os lançamentos (inclusive como conta vinculada de transferências) passam para a conta escolhida. |
| Categoria | Os lançamentos passam para a categoria escolhida, sem subcategoria; as subcategorias da categoria excluída também são excluídas. |
| Subcategoria | Os lançamentos passam para outra subcategoria da mesma categoria ou ficam sem subcategoria. |

No mesmo diálogo há **Arquivar**, que preserva tudo como está. Exclusões e lançamentos movidos são
sincronizados como qualquer alteração.

## Para desenvolvedores

- Regras: `domain/.../calc/{SaldoConta,ResumoPorConta}.kt` — `SaldoConta` (S1) e `ResumoPorConta` (C1); `ContasTest` confere o
  resultado por conta com o golden do protótipo.
- SQL: `data/.../db/dao/ContaResumoDao.kt` e `data/.../repo/ResumoContasRepositoryImpl.kt`; o `ResumoDaoTest`
  compara com o domínio. Exclusão com destino e recálculo de transferência:
  `data/.../repo/CadastroRepositoryImpl.kt` com `ManutencaoCadastrosDao`.
- Telas: `app/.../ui/contas/` (aba Contas, `MovimentoContasScreen`, `ReordenarContas`, `NavegacaoLista` leva o filtro de conta para a lista) e
  `app/.../ui/cadastros/` (edição de conta, categorias e o diálogo de exclusão com destino).
- Grupo: continua gravado em cada lançamento, sem aparecer nas telas (spec 005); veja `domain/.../regra/GrupoInterno.kt`.
- Testes: `ContasTest`, `CadastroRepositoryTest`, `ResumoDaoTest`, `ContasViewModelTest`, `ReordenarContasTest`,
  `ContasScreenshotTest` e `ContasFluxoTest` (instrumentado).
