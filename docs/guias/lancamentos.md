# Primeira abertura e lançamentos

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/formulario_carregado.png" width="260" alt="Tela: Novo lançamento">

Guia da User Story 1 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md). Tudo funciona
sem internet: os dados ficam no banco criptografado do aparelho.

## Primeira abertura

Ao abrir o app pela primeira vez, escolha:

- **Usar lista sugerida** (recomendada): abre a lista dos 10 bancos mais usados no Brasil (Nubank, Itaú, Bradesco,
  Banco do Brasil, Caixa, Santander, Inter, C6 Bank, Mercado Pago e PicPay) para você marcar os que usa; só esses
  viram contas (spec 016). A lista também oferece **Carteira (dinheiro)**, para quem paga em espécie. Entram também 10 categorias, 5 de saída e 5 de entrada (spec 008). **Marcar todos** marca os
  10, e **Voltar** retorna sem gravar nada. Tudo pode ser renomeado ou arquivado depois.
- **Começar vazio**: você cadastra as próprias contas e categorias.

O app **nunca** cria lançamentos de exemplo (FR-026).

As saídas da lista sugerida já vêm ligadas à regra 50/30/20 e cobrem as três faixas: Moradia, Alimentação e
Transporte em **Necessidades**, Lazer em **Desejos** e Investimentos em **Futuro**. As entradas são Salário, Renda
extra, Rendimentos, Vendas e Reembolsos.

## Novo lançamento

Toque no botão **+** da barra inferior, ou numa ação rápida do Início, e escolha o tipo:

| Tipo | O que registra | Categorias oferecidas (FR-014a) |
| --- | --- | --- |
| Entrada | Dinheiro que entra numa conta | Receita ou "ambos" |
| Saída | Dinheiro que sai de uma conta | Despesa ou "ambos" |
| Transferência | Dinheiro entre duas contas suas | Transferência |

Campos: data (`dd/mm/aaaa`), conta, descrição (1–140 caracteres), categoria, subcategoria (opcional),
valor (digitado a partir dos centavos, como nos apps de banco: `4590` vira R$ 45,90; ao criar um lançamento, o teclado já abre no valor), regra 50/30/20 (só nas saídas) e observação (opcional). Campos com problema
mostram a mensagem no próprio campo (FR-002); o valor precisa ser maior que zero e no máximo
R$ 999.999.999,99.

- **Desfazer ao salvar**: num lançamento novo, sem parcelas e sem repetição, a mensagem "Lançamento salvo" traz
  **Desfazer** por pelo menos 5 segundos; tocar nele apaga o que acabou de ser criado (os dois lados, numa
  transferência). Edições, parcelas e repetições não têm esse atalho: para elas, use excluir.
- **Regra 50/30/20**: numa saída, a linha da regra aparece depois de escolher a categoria. A categoria já marca
  Necessidades, Desejos, Futuro ou Fora da regra, e o formulário mostra só uma linha com a faixa e **Mudar**, para
  trocar naquela transação. Só quando a categoria pede a escolha em cada lançamento as quatro opções aparecem, e o app
  pede a escolha ao salvar.
- **Repetir todo mês**: os meses seguintes são criados na hora de salvar e já aparecem na lista (com o selo "futuro"),
  no Início, na regra 50/30/20 e nos relatórios, para você planejar. Sem prazo, ficam criados os 12 meses seguintes, e a
  série anda sozinha a cada abertura do app. O saldo atual das contas continua só com o que já aconteceu. Com uma data
  passada (até um ano), os meses até hoje também são criados.
- **Por quantos meses**: ao ligar "Repetir todo mês", diga por quantos meses (contando este) ele deve repetir, de 1 a
  120. Um contrato de 6 meses cria exatamente 6 lançamentos de uma vez. Deixe vazio para repetir sem fim.
- **Editar ou excluir um mês da repetição**: o app pergunta o alcance.
  - Editar: **Só este mês** ou **Este e os próximos**. "Este e os próximos" leva o valor, a descrição, a categoria, a
    conta, a forma e a observação para os meses seguintes, e cada um mantém a própria data. Desligar "Repetir todo mês"
    com "Este e os próximos" encerra a repetição naquele mês.
  - Excluir: **Só este mês**, **Este e os próximos** (encerra a repetição) ou **Todos os meses**.
  - Numa transferência que se repete, editar vale só para aquele mês.
- **Sugestão**: ao digitar a descrição de um lançamento novo, o app procura o lançamento mais recente
  do mesmo tipo, com a mesma descrição (sem diferenciar maiúsculas e acentos) ou, se não houver, com as mesmas 3
  primeiras palavras, e sugere a categoria, a subcategoria e a regra dele (FR-004). Escolher uma
  categoria manualmente desliga a sugestão.
- **Data futura** é permitida e aparece marcada como "futuro" na lista.

## Forma de transação e parcelas

Toda saída, entrada e transferência tem uma **forma**: Pix, Débito, Crédito ou Boleto. Ela vem preenchida com a última
usada, e cada forma tem as próprias opções, escolhidas na linha **Como** logo abaixo:

| Forma | Opções |
| --- | --- |
| Pix | Na hora, agendado ou parcelado |
| Débito | Na hora, automático ou parcelado |
| Crédito | À vista ou parcelado, no cartão escolhido |
| Boleto | Único ou carnê |

Lançamentos antigos ficam sem forma até você escolher uma.

**Parcelado** (só nas saídas): digite o **total** e a quantidade, de 2 a 72. O app cria uma parcela por mês, a partir
da data escolhida, e os centavos que sobram ficam na primeira. Uma compra no dia 31 tem a parcela de fevereiro no dia
28. Cada parcela aparece com "2/10" na lista. Ao editar ou excluir uma parcela, você escolhe **só esta**, **esta e as
próximas** ou **todas**; as datas não mudam. Parcelas com data futura não entram no saldo de hoje.

## Transferências

Uma transferência entre contas suas é gravada como **dois lançamentos ligados** (FR-001a): uma
"Transf. Saída" na conta de origem e uma "Transf. Entrada" na conta de destino, com o mesmo valor. Na
lista ela aparece **uma vez** (ex.: `Inter → Banco do Brasil`), e editar ou excluir altera os dois lados.
A tela pede só as duas contas, a forma, a data e a descrição: a categoria é gravada sozinha, "TRANSF SAIDA" num lado
e "TRANSF ENTRADA" no outro, como na planilha (spec 006). Transferências nunca entram em Receitas, Despesas ou
Resultado (FR-008).

Um lançamento é tratado como transferência quando tem valor nas colunas de transferência **ou** quando
a categoria é do tipo transferência — mesmo que a categoria tenha sido renomeada.

## Lista e período

A aba **Lançamentos** mostra os registros do **período global** escolhido no topo (o mesmo do Início e da Visão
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
  `SugestaoCategoria.kt`, `SalvarLancamento.kt`, `domain/.../importacao/DedupeKey.kt` (I3).
- Gravação: `data/.../repo/LancamentoRepositoryImpl.kt` materializa `tipo`, `eh_transferencia`,
  `descricao_norm` e `dedupe_key` e marca cada registro como pendente de sincronização.
- Desfazer: se a exclusão ainda não foi enviada à nuvem, o registro é reativado; se já foi, ele é
  recriado com novo id (o outro aparelho pode já ter recebido a exclusão).
