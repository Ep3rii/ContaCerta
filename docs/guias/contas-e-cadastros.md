# Contas, categorias e grupos

Guia da User Story 5 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md): cadastrar suas
próprias contas, categorias, subcategorias e grupos e acompanhar cada conta no período.

## Começo

Na primeira abertura, escolha **Usar lista sugerida** (10 contas, 22 categorias e 9 grupos do documento de
referência, todos editáveis) ou **Começar vazio** (US5-1). Nenhum lançamento de exemplo é criado.

## Aba Contas

No topo, o **saldo total** das contas ativas. Abaixo, uma linha por conta, com o tipo e o **saldo atual**: saldo
inicial + entradas − saídas + transferências recebidas − enviadas de **todo o histórico até hoje** (FR-018).
Lançamentos com data futura ficam de fora.

- Tocar numa conta abre a lista de **Lançamentos já filtrada por ela** (US5-6); "Limpar filtros" volta à lista
  completa. O lápis abre a edição. Contas arquivadas ficam em **Arquivadas (n)**.
- **Transferir entre contas** abre uma nova transferência.
- **Entradas e saídas por conta** mostra o período escolhido (US5-5).
- **Sincronização na nuvem**: o interruptor liga (abre a tela para escolher o arquivo e a senha) ou desliga;
  **Atualizar agora** junta as novidades do arquivo e grava as deste aparelho. Ainda não é automático.

### Entradas e saídas por conta

Usa o mesmo período global das outras telas. O primeiro cartão soma todas as contas; os outros são de cada uma.

| Valor | Como é calculado (FR-018) |
| --- | --- |
| Entradas e Saídas | Do período, sem transferências. Lançamentos futuros dentro do período entram. |
| Transf. recebidas e enviadas | Do período, quando houver. Em categorias de transferência, valores nas colunas Entrada/Saída também contam aqui (regra T2). |
| Resultado | Entradas − Saídas do período. |
| Lançamentos no período | Quantidade de lançamentos no período. |

## Contas

Toque no **+** do topo (ou no lápis de uma conta) para definir:

- **Nome** (até 60 caracteres, sem repetir: "Itaú" e "ITAU" são o mesmo nome);
- **Tipo**: conta corrente, poupança, investimento, carteira ou cartão/outros;
- **Saldo inicial**, que pode ser negativo (ex.: `-150,00`);
- **Cor** e **ícone** do card.

**Reordenar**: com duas ou mais contas ativas, toque no ícone de setas ao lado do **+**. Arraste cada
conta pela alça ou use as setas de subir e descer e toque em **Concluir**; **Cancelar** e o botão voltar
descartam a mudança. A ordem vale em todo o app (a primeira conta vem escolhida em novos lançamentos) e é
sincronizada.

**Arquivar** tira a conta dos formulários de lançamento, mas mantém o histórico e os totais (US5-2). Renomear
vale em todas as telas imediatamente, inclusive nos lançamentos antigos.

## Categorias e subcategorias

Em **Mais → Categorias e subcategorias**:

- **Tipo** da categoria: Receita, Despesa, Transferência ou "Receita e despesa". O formulário de lançamento
  mostra só as compatíveis com o tipo escolhido (FR-014a). Mudar uma categoria para "Transferência" (ou
  deixar de ser) recalcula na hora quais lançamentos dela contam como transferência.
- **Grupo padrão**: novos lançamentos nessa categoria já vêm com esse grupo, que pode ser trocado (US5-4).
- **Subcategorias**: dentro de cada categoria; o nome não se repete dentro da mesma categoria.

## Grupos

Em **Mais → Grupos e regra 50/30/20**, cada grupo tem uma **faixa**: Necessidades, Desejos, Futuro ou Fora da
regra (FR-015). É a faixa que decide em qual parte da regra 50/30/20 os gastos entram.

## Excluir com destino

Excluir uma conta, categoria, subcategoria ou grupo **sem lançamentos** só pede confirmação. Se houver
lançamentos, o app mostra quantos são e pede um **destino** para eles (FR-016, US5-3):

| Cadastro | O que acontece |
| --- | --- |
| Conta | Os lançamentos (inclusive como conta vinculada de transferências) passam para a conta escolhida. |
| Categoria | Os lançamentos passam para a categoria escolhida, sem subcategoria; as subcategorias da categoria excluída também são excluídas. |
| Subcategoria | Os lançamentos passam para outra subcategoria da mesma categoria ou ficam sem subcategoria. |
| Grupo | Os lançamentos passam para o grupo escolhido; categorias que tinham o grupo excluído como padrão passam a usar o destino. |

No mesmo diálogo há **Arquivar**, que preserva tudo como está. Exclusões e lançamentos movidos são
sincronizados como qualquer alteração.

## Para desenvolvedores

- Regras: `domain/.../calc/{SaldoConta,ResumoPorConta}.kt` — `SaldoConta` (S1) e `ResumoPorConta` (C1); `ContasTest` confere o
  resultado por conta com o golden do protótipo.
- SQL: `data/.../db/dao/ContaResumoDao.kt` e `data/.../repo/ResumoContasRepositoryImpl.kt`; o `ResumoDaoTest`
  compara com o domínio. Exclusão com destino e recálculo de transferência:
  `data/.../repo/CadastroRepositoryImpl.kt` com `ManutencaoCadastrosDao`.
- Telas: `app/.../ui/contas/` (aba Contas, `MovimentoContasScreen`, `ReordenarContas`, `NavegacaoLista` leva o filtro de conta para a lista) e
  `app/.../ui/cadastros/` (edição de conta, categorias, grupos e o diálogo de exclusão com destino).
- Testes: `ContasTest`, `CadastroRepositoryTest`, `ResumoDaoTest`, `ContasViewModelTest`, `ReordenarContasTest`,
  `ContasScreenshotTest` e `ContasFluxoTest` (instrumentado).
