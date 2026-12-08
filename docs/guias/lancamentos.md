# Primeira abertura e lançamentos

Guia da User Story 1 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md). Tudo funciona
sem internet: os dados ficam no banco criptografado do aparelho.

## Primeira abertura

Ao abrir o app pela primeira vez, escolha:

- **Usar lista sugerida**: cria as 10 contas, 22 categorias e 9 grupos do documento de referência
  (FR-017). Tudo pode ser renomeado ou arquivado depois.
- **Começar vazio**: você cadastra as próprias contas e categorias.

O app **nunca** cria lançamentos de exemplo (FR-026).

Algumas categorias da lista sugerida já vêm com um **grupo padrão**, usado para pré-preencher o grupo do
lançamento: Receitas → Receita, Reembolsos → Reembolso, TRANSF ENTRADA/SAIDA → Transferência, Poupança e
Investimentos → Futuro financeiro, Dívidas e Ônus Reais → Dívida, Não Classificado → A classificar,
Alimentação/Saúde/Transporte/Contas Essenciais/Moradia/Impostos e Taxas/Educação → Necessidades,
Compras Pessoais/Lazer e Bem-estar → Desejos. As demais (ex.: Cartão de Crédito, Saques, Despesas
Gerais) ficam sem grupo padrão e o grupo é escolhido no lançamento.

## Novo lançamento

Toque no botão **+** da barra inferior, ou numa ação rápida do Início, e escolha o tipo:

| Tipo | O que registra | Categorias oferecidas (FR-014a) |
| --- | --- | --- |
| Entrada | Dinheiro que entra numa conta | Receita ou "ambos" |
| Saída | Dinheiro que sai de uma conta | Despesa ou "ambos" |
| Transferência | Dinheiro entre duas contas suas | Transferência |

Campos: data (`dd/mm/aaaa`), conta, descrição (1–140 caracteres), categoria, subcategoria (opcional),
valor (aceita vírgula: `487,30`, `1.234,56`), grupo e observação (opcional). Campos com problema
mostram a mensagem no próprio campo (FR-002); o valor precisa ser maior que zero e no máximo
R$ 999.999.999,99.

- **Grupo**: ao escolher a categoria, o grupo padrão dela é pré-selecionado e pode ser trocado. Numa saída, os
  botões Necessidades, Desejos e Futuro são atalhos: cada um escolhe o primeiro grupo daquela faixa.
- **Repetir todo mês**: quando a data do mês seguinte chega e você abre o app, ele cria uma cópia do lançamento mais
  recente. Para mudar o valor dali em diante, edite o mais recente; para parar, desligue a opção nele ou exclua-o.
  Com uma data passada (até um ano), os meses até hoje são criados na hora.
- **Sugestão**: ao digitar a descrição de um lançamento novo, o app procura o lançamento mais recente
  com a mesma descrição (sem diferenciar maiúsculas e acentos) ou, se não houver, com as mesmas 3
  primeiras palavras, e sugere a categoria, a subcategoria e o grupo dele (FR-004). Escolher uma
  categoria manualmente desliga a sugestão.
- **Data futura** é permitida e aparece marcada como "futuro" na lista.

## Transferências

Uma transferência entre contas suas é gravada como **dois lançamentos ligados** (FR-001a): uma
"Transf. Saída" na conta de origem e uma "Transf. Entrada" na conta de destino, com o mesmo valor. Na
lista ela aparece **uma vez** (ex.: `Inter → Banco do Brasil`), e editar ou excluir altera os dois lados.
Se você escolher a categoria "TRANSF SAIDA" ou "TRANSF ENTRADA", cada lado recebe a sua, como na
planilha. Transferências nunca entram em Receitas, Despesas ou Resultado (FR-008).

Um lançamento é tratado como transferência quando tem valor nas colunas de transferência **ou** quando
a categoria é do tipo transferência — mesmo que a categoria tenha sido renomeada.

## Lista e período

A lista de Lançamentos mostra os registros do **período global** escolhido no topo (o mesmo da Visão
geral — veja [visao-geral.md](visao-geral.md)), do mais recente para o mais antigo.

## Editar, duplicar e excluir

Na lista, toque no lançamento para editar ou use o menu ⋮:

- **Duplicar**: abre um novo formulário com os mesmos dados e a data de hoje (US1-6).
- **Excluir**: mostra descrição, data e valor e pede confirmação. Depois de excluir, o botão
  **Desfazer** fica disponível na mensagem por pelo menos 5 segundos (FR-003).

Lançamentos importados com **mais de um valor** preenchido no mesmo registro (por exemplo, entrada e
saída — permitido só pela importação da planilha) não podem ser editados no formulário, para não perder
um dos valores; eles podem ser excluídos.

Uma **transferência importada de uma linha só** (sem o par criado pelo app) é editada no próprio
registro: o valor continua na mesma coluna, e numa linha de recebimento a conta dela aparece como
destino. Ela não vira um par ao ser editada.

## Se algo der errado

Se o aparelho não conseguir gravar (por exemplo, armazenamento cheio), o app avisa e **mantém o que
você digitou** no formulário para tentar de novo.

## Para desenvolvedores

- Regras: `domain/.../calc/TransferenciaRule.kt` (T1/T2/L1), `domain/.../lancamento/ValidacaoLancamento.kt`,
  `SugestaoCategoria.kt`, `CasosDeUsoLancamento.kt`, `domain/.../importacao/DedupeKey.kt` (I3).
- Gravação: `data/.../repo/LancamentoRepositoryImpl.kt` materializa `tipo`, `eh_transferencia`,
  `descricao_norm` e `dedupe_key` e marca cada registro como pendente de sincronização.
- Desfazer: se a exclusão ainda não foi enviada à nuvem, o registro é reativado; se já foi, ele é
  recriado com novo id (a nuvem nunca reativa registros excluídos — contracts/sync-protocol.md).
