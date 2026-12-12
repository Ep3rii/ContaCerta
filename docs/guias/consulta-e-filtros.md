# Consulta e filtros de lançamentos

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/filtros_lista.png" width="260" alt="Tela: Busca e filtros">

Guia da User Story 3 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md): encontrar
lançamentos, combinar filtros, ordenar e ver os totais do que está na tela.

## Onde fica

Na aba **Lançamentos** (ou em **Início → Ver todas**), abaixo do seletor de período global:

1. **Buscar na descrição**: campo de busca. O botão ✕ apaga o texto.
2. **Data · Entrada · Saída**: ordenação. O campo ativo fica destacado, com uma seta indicando o sentido.
3. **Filtros**: abre o painel de filtros. Com filtros ativos, o botão mostra a quantidade, por exemplo
   "Filtros (2)", e aparece **Limpar filtros** ao lado.
4. **Fichas dos filtros**: cada filtro em uso aparece embaixo como uma ficha (por exemplo "Alimentação ✕"); tocar
   nela tira só aquele filtro (spec 017).
5. **Toque longo** num lançamento abre as mesmas ações do ⋮: editar, duplicar e excluir.

No rodapé, sempre visível: a quantidade de lançamentos encontrados, a soma das entradas, a soma das saídas
e o saldo (verde se ≥ 0, vermelho se < 0).

## Busca

A busca procura o texto **em qualquer parte da descrição**, sem diferenciar maiúsculas e minúsculas e
**ignorando acentos**: "pao" encontra "Supermercado Pão de Açúcar" e "PADARIA" encontra "Padaria"
(US3-1). O resultado é atualizado enquanto você digita.

## Filtros

O painel tem os filtros abaixo. Todos se combinam entre si, com a busca e com o período global: um
lançamento só aparece se atender a todos eles (US3-2).

| Filtro | Opções |
| --- | --- |
| Conta | Todas ou uma conta |
| Categoria | Todas ou uma categoria |
| Forma de transação | Todas, Pix, Débito, Crédito, Boleto ou não informada |
| Regra 50/30/20 | Todas ou uma faixa (com o nome que você deu a ela) ou Fora da regra; mostra só despesas |

O período (semana, mês, ano, tudo ou datas escolhidas) fica só no topo da tela, e não no painel (spec 012).

Contas e categorias **arquivadas** continuam disponíveis no painel, porque lançamentos antigos podem
usá-las.

**Limpar filtros** volta tudo ao padrão (sem busca, sem filtros), mas **mantém o período global** e a
ordenação escolhida (US3-5). Se nenhum lançamento atende aos filtros, a lista mostra "Nenhum lançamento
encontrado" com um atalho para limpar.

## Ordenação

Toque em **Data**, **Entrada** ou **Saída** para ordenar por esse campo, do maior para o menor (as datas,
da mais recente para a mais antiga). Tocar de novo no mesmo campo inverte o sentido (US3-4). Quando dois
lançamentos empatam, o mais recente vem primeiro.

Ordenando por data, a lista ganha um **cabeçalho por dia**, por exemplo "Terça-feira, 10/03/2026" (US3-6).
Nas outras ordenações, cada linha mostra a própria data.

## Totais do rodapé

| Total | Como é calculado (FR-012) |
| --- | --- |
| Encontrados | Quantidade de linhas da lista; uma transferência entre suas contas conta uma vez |
| Entradas | Soma das entradas dos lançamentos encontrados, sem transferências |
| Saídas | Soma das saídas dos lançamentos encontrados, sem transferências |
| Saldo | Entradas − Saídas |

## Transferências na lista

Uma transferência feita no app aparece **uma vez**, como "Origem → Destino". Com o filtro de **Conta**
ativo, ela aparece do lado da conta filtrada: na conta de origem, como saída; na de destino, como entrada.
Transferências nunca entram nas somas do rodapé.

## Muitos lançamentos

A lista é carregada em páginas conforme você rola, então continua fluida com dezenas de milhares de
lançamentos (US3-6). Filtros e totais são calculados no banco do aparelho, sem carregar tudo na memória.

## Para desenvolvedores

- Regra F1: `domain/.../filter/FiltroLancamentos.kt` (`FiltroLancamentos`, `Ordenacao`, `TotaisFiltro`)
  define o que entra, em que ordem e como somar. É a referência de comportamento.
- SQL: `data/.../db/dao/LancamentoFiltroDao.kt` (`ConsultaSql` monta a consulta com parâmetros; a busca
  usa a coluna `descricao_norm`, já sem acentos) e `data/.../repo/ConsultaLancamentosRepositoryImpl.kt` (Paging 3,
  páginas de 60). O teste `LancamentoFiltroDaoTest` compara o SQL com o domínio em várias combinações de
  filtro, período e ordenação.
- Tela: `app/.../ui/lancamentos/LancamentosViewModel.kt` (filtro, ordenação, cabeçalhos por dia com
  `insertSeparators`), `LancamentosScreen.kt` e `FiltrosSheet.kt`.
- Testes: `FiltroLancamentosTest` (domínio), `LancamentosViewModelTest`, `FiltrosScreenshotTest`
  (Roborazzi) e `FiltrosFluxoTest` (instrumentado, cenários US3-1 a US3-5).
