# Importação e exportação de planilhas

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/importar_resumo.png" width="260" alt="Tela: Resumo da importação">

Guia da User Story 4 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md): trazer o histórico
da planilha "Finanças Pessoal" (ou de qualquer planilha no mesmo formato) e levar a lista filtrada para o
Excel. O formato exato está em [contracts/file-formats.md](../../specs/001-controle-financas-pessoais/contracts/file-formats.md).

## Importar

Abra **Mais → Importar planilha** e toque em **Escolher arquivo**. O seletor de arquivos do Android aceita
`.xlsx`, `.xls` e `.csv`, do aparelho ou de apps como Google Drive.

1. **Leitura**: o app lê o arquivo mostrando quantas linhas já leu. **Cancelar** interrompe sem alterar nada.
2. **Modo** (só se você já tiver lançamentos):
   - **Acrescentar (sem duplicados)**: mantém o que você tem e ignora lançamentos iguais aos que já existem
     ou repetidos no próprio arquivo (mesma data, conta, descrição e os quatro valores).
   - **Substituir tudo**: exclui todos os lançamentos atuais e grava os da planilha. Contas, categorias e
     grupos são mantidos. Pede uma confirmação explícita e **não pode ser desfeito**; faça um backup antes
     se tiver dúvida.
3. **Resumo**: antes de gravar, o app mostra lançamentos a importar, duplicados ignorados, linhas sem data,
   sem valor ou com valor inválido, abas lidas e ignoradas e os cadastros que serão criados. **Importar**
   grava tudo de uma vez; se algo falhar, nada é alterado.

### Quais abas e colunas são lidas

O app entende planilhas do próprio ContaCerta, de bancos e de outros apps, em **português e inglês** (spec 009):

- **Cabeçalho**: é procurado nas **20 primeiras linhas**, então extratos com título, logo ou período em cima são
  lidos. Uma aba é lida se tiver uma coluna de **data** e uma de **descrição** ou de **valor**. As outras abas são
  ignoradas e listadas no resumo.
- **Nomes de coluna** (sem diferenciar acentos, maiúsculas e pontuação):

| Campo | Português | Inglês |
| --- | --- | --- |
| Data | Data, Data Lançamento, Dt. Movimento, Data da Compra | Date, Transaction Date, Posted Date |
| Descrição | Descrição, Histórico, Lançamento, Estabelecimento, Detalhes | Description, Details, Payee, Merchant, Memo, Title |
| Entrada | Entrada, Crédito, Receita | Credit, Income, Deposit, Money In |
| Saída | Saída, Débito, Despesa | Debit, Expense, Withdrawal, Money Out |
| Valor único | Valor, Valor (R$), Montante | Amount, Value |
| Sentido do valor | Tipo, Natureza, D/C | Type, DR/CR |
| Conta | Conta, Banco | Account, Bank |
| Categoria, Subcategoria, Grupo | Categoria, Subcategoria, Grupo | Category, Subcategory, Group |

- **Data sem nome conhecido**: se nenhuma coluna se chama "Data", o app procura a coluna em que as primeiras linhas
  são todas datas.
- **Coluna de valor única**: valor negativo é saída e positivo é entrada. Uma coluna de tipo (D/C, Débito/Crédito,
  Debit/Credit) ou um sufixo no valor (`12,90 D`) tem prioridade sobre o sinal.
- Colunas que faltam recebem um padrão: conta = nome da aba, categoria = "Não Classificado", grupo = "A
  classificar". Descrição vazia vira "(sem descrição)".

### Datas e valores

| Aceito | Exemplos |
| --- | --- |
| Datas | `10/03/2026`, `10-03-26`, `10.03.2026`, `2026-03-10`, com hora no fim, `10/mar/2026`, `10 de março de 2026`, `Mar 10, 2026`, células de data do Excel, número serial (`46091`) |
| Valores | `R$ 1.234,56`, `1.234,56`, `1234,56`, `1,234.56`, `1234.56`, `-487,30`, `(487,30)`, `45,00-`, `45,00 D`, `-$45.00`, `USD 10.00`, `€10`, números das células |

- **Dia ou mês primeiro**: em `03/10/2026`, o app olha as outras datas da aba: um número acima de 12 diz qual é o dia.
  Sem essa pista, cabeçalho em inglês lê mês primeiro, e em português, dia primeiro.
- **Números ambíguos**: `1,234` é R$ 1,23 numa planilha em português e 1.234 numa em inglês.

### Ajuste das colunas

Quando o app não tem certeza, ele pergunta antes de ler o arquivo, na tela **Ajuste as colunas** (spec 010):

- **Nenhuma aba com cabeçalho reconhecível**: a tela abre na primeira aba com dados, com o que deu para adivinhar
  (por exemplo, a coluna de data pelo conteúdo).
- **Uma só coluna de valor, sem sinal negativo nem coluna de tipo** (fatura de cartão, por exemplo): a tela pergunta
  se os **valores positivos são entradas ou saídas**.

Na tela, escolha a **linha dos títulos** (ou "A planilha não tem títulos"), o que é **cada coluna** (Data,
Descrição, Valor com sinal, Entrada, Saída, Tipo D/C, Conta, Categoria, Subcategoria, Grupo, transferências ou
Ignorar), a ordem das **datas** quando ela pode ser ambígua e a **conta** dos lançamentos quando a planilha não tem
uma coluna de conta. **Continuar** só fica ativo com uma data e uma descrição ou um valor.

O ajuste fica **guardado neste aparelho** pelos títulos das colunas: a próxima planilha com as mesmas colunas (o
extrato do mês seguinte, por exemplo) entra direto. No **resumo**, **Ajustar colunas** reabre a tela a qualquer
momento, se algo saiu diferente do esperado.

### Revisar antes de importar

No resumo, a área **Revisar antes de importar** (spec 011) aparece quando há algo para decidir:

- **Linhas com problema**: as linhas sem data válida ou com valor ilegível aparecem com a aba, o número da linha, a
  descrição e o texto original. **Corrigir** abre uma janela para informar a data, o valor e se é entrada ou saída; a
  linha passa a entrar na importação (e na checagem de duplicados). **Ignorar** desfaz a correção. Linhas sem nenhum
  valor, como "Saldo anterior", não aparecem. São mostradas as 30 primeiras; as demais continuam ignoradas.
- **Categorias novas**: para cada categoria que não existe no app, escolha **Criar** ou **Usar** uma que você já
  tem. **Para todas as categorias novas** aplica a mesma escolha a todas de uma vez.
- **Contas novas**: a mesma escolha, conta por conta.

Cada escolha refaz o resumo na hora. Nada é gravado antes de **Importar**.

Valores negativos nas colunas de entrada e saída viram positivos (a coluna já diz o sentido). Mais de duas casas
decimais são arredondadas para centavos. São ignoradas e contadas no resumo: linhas sem data válida (ex.:
`31/02/2026`), linhas sem nenhum valor e linhas com valor ilegível ou acima de R$ 999.999.999,99. Linhas totalmente
vazias são puladas.

### Cadastros novos

Contas, categorias, subcategorias e grupos que ainda não existem são criados e aparecem no resumo. A
comparação ignora acentos e maiúsculas: "nubank" na planilha usa a conta "Nubank" que você já tem.
Categorias novas aceitam entrada e saída, exceto "TRANSF ENTRADA" e "TRANSF SAIDA", que são de
transferência. Grupos com nome da regra 50/30/20 (ex.: "Necessidades", "Dívida") entram na faixa
correspondente; os demais ficam fora da regra, e o resumo mostra quais são.

### Desfazer a última importação

Depois de importar no modo **acrescentar**, a tela de importação mostra **Desfazer última importação**.
Confirmando, o app exclui todos os lançamentos criados por ela (inclusive os que você editou depois) e as
contas, categorias, subcategorias e grupos que ela criou e que não estejam em uso. Só a última importação
pode ser desfeita, e importações no modo **substituir tudo** não oferecem essa opção. As exclusões são
sincronizadas como qualquer outra.

### Quando o arquivo não pode ser lido

Arquivo corrompido, protegido por senha ou sem nenhuma aba com Data e Descrição: o app explica o formato
esperado e **nada é alterado**.

## Exportar

Na aba **Lançamentos**, toque em **Exportar** (ou use **Mais → Exportar lançamentos**) e escolha **Exportar CSV** ou
**Exportar XLSX**. Depois,
**Salvar em arquivo** (você escolhe a pasta) ou **Compartilhar** (e-mail, Drive, WhatsApp etc.).

- O arquivo contém **a lista que está na tela**: período global, busca, filtros e ordenação.
- Uma transferência feita no app sai em **duas linhas**, uma para cada conta.
- Nome sugerido: `contacerta-lancamentos-AAAAMMDD-HHMM.csv` (ou `.xlsx`).

| Formato | Como abre no Excel |
| --- | --- |
| CSV | `;` como separador, UTF-8 com BOM, datas `dd/mm/aaaa`, valores `1234,56` (sem símbolo nem milhar), zero como célula vazia. Abre direto no Excel em português. |
| XLSX | Aba "Lançamentos" com as mesmas colunas, datas como datas, valores como números com duas casas, cabeçalho em negrito e congelado. |

Colunas: Data, Conta, Descrição, Categoria, Subcategoria, Entrada, Saída, Transf Entrada, Transf Saída,
Conta Vinculada, Grupo 50/30/20. Um arquivo exportado pode ser importado de volta: no modo acrescentar,
nada é duplicado.

## Desempenho

Uma planilha de 10.000 linhas é lida e gravada em poucos segundos (o teste exige menos de 30 s). Arquivos
.xlsx e .csv são lidos linha a linha, com memória constante; um .xls (formato antigo, até 65.536 linhas por
aba) é carregado inteiro.

## Para desenvolvedores

- Regras: `domain/.../importacao/` — `MapeamentoColunas` (I1), `ParserLinha` (I2), `LeituraPlanilha` e
  `PlanoImportacao` (I3, I4, FR-023), `DedupeKey` (I3); exportação em `domain/.../exportacao/LinhaExportacao`.
- Arquivos: `data/.../files/` (leitores e escritores, ADR 0003) e `data/.../repo/ImportacaoRepository.kt`,
  `ExportacaoRepository.kt`. Tabela local `importacoes` (banco versão 2, migração automática).
- Tela: `app/.../ui/importar/`, `app/.../ui/lancamentos/ExportarMenu.kt`, `app/.../arquivos/ArquivosDoAparelho.kt`
  (seletor de arquivos e `FileProvider`).
- Fixtures: `data/src/test/resources/fixtures/` geradas por `scripts/gerar-fixtures.mjs` e salvas pelo Excel
  com `scripts/converter-fixtures-excel.ps1` (que remove nome de usuário e caminhos dos arquivos).
- Testes: `MapeamentoColunasTest`, `ParserLinhaTest`, `PlanoImportacaoTest`, `XlsxReaderTest`,
  `XlsCsvReaderTest`, `ExportacaoTest`, `ImportacaoRepositoryTest`, `ExportacaoRepositoryTest`,
  `ImportarViewModelTest`, `ImportarScreenshotTest`, `MigracaoTest` e `ImportarFluxoTest` (instrumentado).
