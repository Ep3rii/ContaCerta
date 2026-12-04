# Feature Specification: Controle de Finanças Pessoais (ContaCerta v1)

**Feature Branch**: `001-controle-financas-pessoais`

**Created**: 2026-12-04

**Status**: Draft

**Input**: User description: "Com base no documento 'Finanças Pessoal' (protótipo HTML), criar um app
Android de controle de finanças pessoais. Dados locais com sincronização na nuvem; contas, categorias e
grupos editáveis pelo usuário."

**Documento de referência**: protótipo web "Finanças Pessoal" (HTML único com Visão geral, Lançamentos,
Contas, Categorias 50/30/20 e Importar/Dados). Esta spec preserva as regras de cálculo do protótipo e
amplia o produto para uso diário no celular.

## Glossário

| Termo | Significado |
|-------|-------------|
| Lançamento | Movimentação financeira registrada em uma conta, em uma data. |
| Entrada / Receita | Dinheiro que entra (salário, rendimento, reembolso). |
| Saída / Despesa | Dinheiro que sai (compras, contas, prestações, aplicações). |
| Transferência | Movimentação entre duas contas do próprio usuário. Não é receita nem despesa. |
| Resultado | Receitas − Despesas do período, sempre **excluindo** transferências. |
| Grupo | Classificação do lançamento usada pela regra 50/30/20 (ex.: Necessidades, Desejos). |
| Período global | Mês e ano selecionados que filtram todas as telas ao mesmo tempo. |

## Clarifications

### Session 2026-12-04

- Q: Ao entrar na mesma conta em um aparelho que já tem dados locais, como tratar contas, categorias,
  subcategorias e grupos com o mesmo nome? → A: Mesclar automaticamente pelo nome normalizado (sem
  diferenciar maiúsculas/acentos); os lançamentos passam a apontar para o cadastro único.
- Q: O arquivo de "Backup completo" deve ser protegido por senha? → A: Senha opcional; o usuário escolhe
  entre backup criptografado com senha ou arquivo aberto (com aviso de dados sensíveis).
- Q: No login por e-mail, código de verificação ou link? → A: Somente código de verificação de
  6 dígitos digitado no app (sem link mágico).
- Q: O usuário pode desfazer uma importação inteira após confirmá-la? → A: Sim, somente a última
  importação no modo "acrescentar"; remove seus lançamentos e os cadastros criados por ela que não
  estejam em uso; não se aplica a "substituir tudo".
- Q: Período global com mês escolhido e ano "Todos" é permitido? → A: Não; ao escolher um mês com ano
  "Todos", o ano mais recente com dados é selecionado automaticamente.
- Q: Transferência criada no formulário é gravada como um lançamento ou dois? → A: Dois lançamentos
  vinculados ("Transf. Saída" na origem e "Transf. Entrada" no destino), exibidos, editados e excluídos
  como uma única transferência.
- Q: Lançamentos com data futura entram nos totais do período? → A: Sim, entram normalmente em todos os
  totais do período (marcados como "futuro"); apenas o saldo atual da conta ignora datas após hoje.
- Q: Ao restaurar um backup com dados existentes (e/ou logado na nuvem), o que acontece? → A: O app
  pergunta a cada restauração: "substituir tudo" (dupla confirmação) ou "mesclar" (acrescenta sem
  duplicados); com conta ativa, o resultado é sincronizado para a nuvem e demais aparelhos.
- Q: O formulário deve filtrar as categorias pelo tipo do lançamento? → A: Sim; mostra só categorias
  compatíveis (Saída: despesa/ambos; Entrada: receita/ambos; Transferência: transferência); a
  importação aceita qualquer combinação.
- Q: Tempo em segundo plano antes de exigir novo desbloqueio? → A: Padrão 1 minuto; opções:
  imediatamente, 30 s, 1 min, 5 min, 15 min.
- Q: Qual tipo recebe cada categoria da lista sugerida? → A: Receita: Receitas, Reembolsos;
  Transferência: TRANSF ENTRADA, TRANSF SAIDA; Ambos: Poupança e Investimentos, Não Classificado,
  Pagamentos a Terceiros, Saques, Doações e Ajuda Familiar; Despesa: as outras 13.
- Q: Dados de exemplo (demonstração) devem ser sincronizados com a nuvem? → A: Recurso removido: o app
  não terá dados de exemplo/demonstração em nenhuma tela.
- Q: Transferência pela categoria é reconhecida pelo nome ou pelo tipo da categoria? → A: Pelo tipo
  "transferência" (as sugeridas "TRANSF ENTRADA"/"TRANSF SAIDA" já têm esse tipo); renomear não muda
  o cálculo.
- Q: Quais configurações são sincronizadas entre aparelhos? → A: Só as metas 50/30/20; tema, bloqueio,
  ocultar valores e período global ficam por aparelho.
- Q: Usuário sem conta na nuvem pode apagar seus dados pelo app? → A: Sim, "Apagar todos os dados deste
  aparelho", com dupla confirmação.
- Q: O prazo de 1 minuto de sincronização vale com o app fechado no aparelho que recebe? → A: Não; vale
  com o app aberto (ao abrir, sincroniza na hora); em segundo plano, até 15 minutos; sem notificação push.
- Q: Lançamento em categoria de transferência com valor na coluna Entrada/Saída conta como transferência?
  → A: Sim; o valor de Entrada conta como recebido e o de Saída como enviado (Transferido e saldo da
  conta), sempre fora de Receitas, Despesas e Resultado.
- Q: O protótipo permite "mês de todos os anos"; o app mantém a proibição? → A: Sim; a proibição é
  mantida e registrada como divergência D4 em `docs/referencia/README.md`, sem números golden para essa
  combinação.
- Q: Com despesas e nenhuma receita no período, mostrar o alerta "gastou a mais do que recebeu"? → A: Sim,
  com o total gasto como diferença (diverge do protótipo; registrado como D5).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registrar e gerenciar lançamentos (Priority: P1)

Como pessoa que controla o próprio dinheiro, quero registrar rapidamente entradas, saídas e
transferências entre minhas contas, editar e excluir registros, para manter meu histórico financeiro
correto mesmo sem internet.

**Why this priority**: sem lançamentos não existe nenhum outro valor no app; é o núcleo do produto e
sozinho já substitui a planilha.

**Independent Test**: instalar o app em modo avião, criar uma entrada, uma saída e uma transferência,
editar uma e excluir outra; os registros persistem após fechar e reabrir o app.

**Acceptance Scenarios**:

1. **Given** o app aberto sem internet, **When** o usuário toca em "Novo lançamento", escolhe "Saída",
   informa data 10/03/2026, conta "Nubank", descrição "Supermercado", categoria "Alimentação",
   subcategoria "Mercado", valor "R$ 487,30" e grupo "Necessidades" e salva, **Then** o lançamento
   aparece na lista com o valor em vermelho, uma confirmação é exibida e ele permanece após reiniciar o app.
2. **Given** o formulário de novo lançamento, **When** o usuário tenta salvar sem data, sem descrição ou
   com valor zero, **Then** o app impede o salvamento e indica, no próprio campo, o que falta.
3. **Given** duas contas cadastradas, **When** o usuário registra uma transferência de R$ 500,00 de
   "Inter" para "Banco do Brasil", **Then** o app cria dois lançamentos vinculados — "Transf. Saída" de
   R$ 500,00 no Inter (conta vinculada: Banco do Brasil) e "Transf. Entrada" de R$ 500,00 no Banco do
   Brasil (conta vinculada: Inter) —, exibidos na lista como uma única transferência; editar ou excluir
   qualquer um dos lados altera/exclui os dois; o Resultado do período não muda e o Transferido aumenta
   R$ 500,00.
4. **Given** um lançamento existente, **When** o usuário o edita e salva, **Then** todos os totais,
   gráficos e saldos refletem a alteração imediatamente.
5. **Given** um lançamento existente, **When** o usuário pede para excluir, **Then** o app mostra
   descrição, data e valor e pede confirmação; após confirmar, o registro some e a opção "Desfazer"
   fica disponível por pelo menos 5 segundos.
6. **Given** um lançamento recém-criado, **When** o usuário escolhe "Duplicar", **Then** um novo
   formulário é aberto com os mesmos dados e a data de hoje.

---

### User Story 2 - Visão geral do período (Priority: P1)

Como usuário, quero abrir o app e ver, para o mês/ano escolhido, quanto recebi, quanto gastei, o
resultado, quanto transferi entre contas e para onde foi meu dinheiro.

**Why this priority**: é a resposta à pergunta "como estão minhas finanças?" — a razão de abrir o app
todos os dias.

**Independent Test**: com um conjunto conhecido de lançamentos (cadastrados ou importados de uma
planilha de teste), selecionar
"Março/2026" e conferir cada indicador contra os valores calculados manualmente.

**Acceptance Scenarios**:

1. **Given** lançamentos em vários meses, **When** o usuário seleciona mês "Março" e ano "2026" no
   filtro global, **Then** a tela mostra: Receitas, Despesas, Resultado (verde se ≥ 0, vermelho se < 0),
   Transferido (soma das transferências recebidas, fora do resultado) e quantidade de lançamentos.
2. **Given** o filtro global "Todos os meses / Todos os anos", **When** o usuário abre a visão geral,
   **Then** os indicadores consideram todos os lançamentos e o rótulo do período diz "Todos os meses de
   todos os anos".
   Se o usuário escolher um mês específico enquanto o ano está em "Todos", o ano mais recente com dados
   é selecionado automaticamente (não existe "mês de todos os anos").
3. **Given** um ano selecionado, **When** a visão geral é exibida, **Then** um gráfico de barras mostra
   receitas × despesas de janeiro a dezembro daquele ano (sem transferências); com "Todos os anos", usa o
   ano mais recente que tenha dados.
4. **Given** despesas no período, **When** a visão geral é exibida, **Then** um gráfico de rosca mostra a
   participação das 7 maiores categorias de despesa e agrupa o restante em "Outras", com legenda de
   percentual e valor; e uma lista mostra as 8 maiores categorias com barra proporcional.
5. **Given** um período sem despesas, **When** a visão geral é exibida, **Then** os gráficos mostram um
   estado vazio explicativo em vez de gráficos em branco.
6. **Given** o período selecionado, **When** o usuário muda de tela, **Then** o mesmo período continua
   aplicado em todas as telas e é lembrado na próxima abertura do app.

---

### User Story 3 - Consultar, filtrar e ordenar lançamentos (Priority: P2)

Como usuário, quero encontrar qualquer movimentação por texto, conta, categoria, grupo, mês ou
intervalo de datas e ver o total do que filtrei.

**Why this priority**: conferência de extrato e busca de gastos específicos são usos frequentes, mas
dependem de já haver lançamentos.

**Independent Test**: com um conjunto conhecido de lançamentos importado de uma planilha de teste,
buscar "supermercado" na conta "Nubank" e conferir a
quantidade de resultados e os totais exibidos.

**Acceptance Scenarios**:

1. **Given** a lista de lançamentos, **When** o usuário digita "pix" na busca, **Then** apenas
   lançamentos cuja descrição contém "pix" (sem diferenciar maiúsculas/minúsculas e acentos) aparecem.
2. **Given** filtros de conta, categoria, grupo, mês, data inicial e data final, **When** combinados,
   **Then** a lista atende a todos ao mesmo tempo e também respeita o período global.
3. **Given** uma lista filtrada, **When** exibida, **Then** o rodapé mostra quantidade encontrada, total
   de entradas, total de saídas e saldo do filtro (sem transferências).
4. **Given** a lista, **When** o usuário escolhe ordenar por data, entrada ou saída, **Then** a lista é
   ordenada; repetir a escolha inverte a ordem. Padrão: data mais recente primeiro.
5. **Given** filtros aplicados, **When** o usuário toca em "Limpar filtros", **Then** todos os filtros da
   lista voltam ao padrão (o período global é mantido).
6. **Given** mais de 10.000 lançamentos, **When** o usuário rola a lista, **Then** a rolagem é contínua
   e fluida, com cabeçalhos agrupando por dia.

---

### User Story 4 - Importar planilha e exportar dados (Priority: P2)

Como usuário que já mantém a planilha "Finanças Pessoal", quero importar meus dados históricos de
arquivos Excel/CSV e exportar o que filtrei para abrir no Excel.

**Why this priority**: elimina a barreira de migração; sem ela, o usuário teria de redigitar anos de
histórico.

**Independent Test**: importar uma planilha de teste com várias abas e conferir o resumo (abas lidas,
lançamentos importados, linhas ignoradas) e os totais resultantes.

**Acceptance Scenarios**:

1. **Given** um arquivo .xlsx, .xls ou .csv escolhido pelo seletor de arquivos do Android, **When** o
   usuário importa, **Then** são lidas todas as abas cuja primeira linha contém as colunas "Data" e
   "Descrição"; demais abas são ignoradas e listadas no resumo.
2. **Given** colunas reconhecidas por nome (Conta, Categoria, Subcategoria, Entrada, Saída,
   Transf. Entrada, Transf. Saída, Conta Vinculada, Grupo), **When** importadas, **Then** cada coluna é
   mapeada para o campo correspondente; colunas ausentes recebem padrão (conta = nome da aba,
   categoria = "Não Classificado", grupo = "A classificar").
3. **Given** datas em `dd/mm/aaaa`, `dd-mm-aa`, `aaaa-mm-dd` ou data serial do Excel, e valores como
   `R$ 1.234,56`, `1234,56` ou números, **When** importados, **Then** são interpretados corretamente e
   valores negativos são convertidos em valor absoluto.
4. **Given** linhas sem data válida ou sem nenhum valor, **When** importadas, **Then** são ignoradas e
   contadas no resumo.
5. **Given** já existirem lançamentos no app, **When** o usuário importa, **Then** o app pergunta se deve
   **acrescentar** (ignorando duplicados: mesma data, conta, descrição e valores) ou **substituir tudo**;
   "substituir" exige confirmação explícita.
6. **Given** contas ou categorias da planilha que ainda não existem, **When** importadas, **Then** são
   criadas automaticamente e informadas no resumo.
7. **Given** a lista filtrada, **When** o usuário escolhe "Exportar CSV", **Then** é gerado um arquivo
   com separador `;`, codificação UTF-8 com BOM, datas `dd/mm/aaaa`, valores com vírgula decimal e as
   colunas Data, Conta, Descrição, Categoria, Subcategoria, Entrada, Saída, Transf Entrada, Transf Saída,
   Conta Vinculada, Grupo 50/30/20; o arquivo pode ser salvo ou compartilhado.
8. **Given** um arquivo corrompido ou sem abas compatíveis, **When** importado, **Then** nada é alterado
   e uma mensagem explica o formato esperado.
9. **Given** uma importação concluída no modo "acrescentar", **When** o usuário escolhe "Desfazer última
   importação" e confirma, **Then** todos os lançamentos criados por ela são removidos (inclusive os
   editados depois), as contas/categorias/subcategorias/grupos criados por ela que não tenham outros
   lançamentos também são removidos e os totais voltam ao estado anterior; importações no modo
   "substituir tudo" não oferecem essa opção.

---

### User Story 5 - Contas, categorias e grupos personalizáveis (Priority: P2)

Como usuário, quero cadastrar minhas próprias contas bancárias, categorias, subcategorias e grupos e
ver o desempenho de cada conta no período.

**Why this priority**: cada pessoa tem bancos e categorias diferentes; listas fixas tornam o app
inútil para quem não tem exatamente aqueles bancos.

**Independent Test**: criar a conta "Carteira" com saldo inicial R$ 100,00, registrar uma saída de
R$ 30,00 nela e conferir o card da conta e o saldo atual (R$ 70,00).

**Acceptance Scenarios**:

1. **Given** a primeira abertura do app, **When** o usuário inicia, **Then** ele pode começar com a lista
   sugerida (10 contas, 22 categorias e 9 grupos do documento de referência) ou com listas vazias.
2. **Given** a tela de contas, **When** o usuário cria, renomeia, define saldo inicial, escolhe cor/ícone
   ou arquiva uma conta, **Then** as alterações valem em todas as telas; contas arquivadas somem dos
   formulários mas mantêm o histórico.
3. **Given** uma categoria em uso, **When** o usuário tenta excluí-la, **Then** o app oferece mover os
   lançamentos para outra categoria antes de excluir, ou arquivá-la.
4. **Given** uma categoria, **When** o usuário define um grupo padrão para ela, **Then** novos
   lançamentos nessa categoria já vêm com esse grupo pré-selecionado (podendo ser alterado).
   No formulário, a lista de categorias mostra apenas as compatíveis com o tipo escolhido: Saída →
   categorias de despesa ou "ambos"; Entrada → receita ou "ambos"; Transferência → transferência; ao
   trocar o tipo, uma categoria incompatível já escolhida é limpa.
5. **Given** o período selecionado, **When** o usuário abre "Contas", **Then** vê o consolidado de todas
   as contas (resultado, entradas, saídas, transferências) e um card por conta com entradas, saídas,
   transferências recebidas/enviadas, resultado do período, saldo atual e quantidade de lançamentos.
6. **Given** o card de uma conta, **When** o usuário toca nele, **Then** abre a lista de lançamentos
   já filtrada por aquela conta.

---

### User Story 6 - Regra 50/30/20, categorias e alertas (Priority: P3)

Como usuário, quero comparar meus gastos com a regra 50/30/20 e receber alertas claros sobre o período,
para saber onde ajustar.

**Why this priority**: gera insight e mudança de comportamento, mas depende das histórias anteriores.

**Independent Test**: com receitas de R$ 10.000,00 e saídas de R$ 6.000,00 em Necessidades, R$ 2.000,00
em Desejos e R$ 1.000,00 em Futuro financeiro, conferir 60% (acima da meta), 20% (dentro) e 10%
(abaixo da meta) e os alertas correspondentes.

**Acceptance Scenarios**:

1. **Given** receitas no período, **When** a regra é exibida, **Then** mostra para cada faixa o valor
   realizado, o percentual sobre as receitas e a meta: Necessidades (grupos "Necessidades" + "Dívida")
   meta ≤ 50%; Desejos (grupo "Desejos") meta ≤ 30%; Futuro (grupo "Futuro financeiro") meta ≥ 20%;
   cada faixa sinalizada como dentro ou fora da meta.
2. **Given** um período sem receitas, **When** a regra é exibida, **Then** aparece "Sem receitas no
   período para calcular a regra" em vez de percentuais.
3. **Given** o período, **When** os alertas são gerados, **Then** incluem, quando aplicável: gasto acima
   do recebido (com a diferença; também quando não houve receitas, mostrando o total gasto) ou valor que
   sobrou; maior categoria de despesa e seu percentual; futuro abaixo da meta e necessidades acima da
   meta (só quando há receitas); se nenhum se aplicar, uma mensagem neutra.
4. **Given** a tela de categorias, **When** o usuário toca em uma categoria, **Then** vê o detalhamento
   por subcategoria (valor e percentual; "Sem subcategoria" quando vazio) e pode voltar ao resumo.
5. **Given** o usuário, **When** ajusta as metas (ex.: 60/20/20) nas configurações, **Then** cálculos e
   alertas passam a usar as novas metas, desde que somem 100%.

---

### User Story 7 - Conta na nuvem e sincronização (Priority: P3)

Como usuário, quero entrar com minha conta para ter meus dados salvos na nuvem e sincronizados entre
meus aparelhos Android, sem perder nada ao trocar de celular.

**Why this priority**: protege contra perda do aparelho e permite uso em mais de um dispositivo, mas o
app já entrega valor completo offline.

**Independent Test**: criar lançamentos offline no aparelho A, entrar na conta, ficar online e conferir
que aparecem no aparelho B logado na mesma conta; editar no B e conferir no A.

**Acceptance Scenarios**:

1. **Given** o app em uso sem conta, **When** o usuário decide entrar (e-mail com código de verificação ou
   conta Google), **Then** os dados locais existentes são enviados para a nuvem sem duplicação; contas,
   categorias, subcategorias e grupos com o mesmo nome (sem diferenciar maiúsculas/acentos) de um que já
   esteja na nuvem são mesclados automaticamente em um único cadastro, e seus lançamentos passam a apontar
   para ele.
2. **Given** alterações feitas offline, **When** a conexão volta, **Then** a sincronização ocorre
   automaticamente em segundo plano e um indicador mostra "Sincronizado", "Sincronizando…", "Pendente"
   ou "Erro" com a data/hora da última sincronização.
3. **Given** o mesmo lançamento editado em dois aparelhos, **When** sincronizados, **Then** prevalece a
   edição mais recente e nenhum outro registro é afetado.
4. **Given** um lançamento excluído em um aparelho, **When** sincronizado, **Then** ele é excluído nos
   demais aparelhos e não reaparece.
5. **Given** um aparelho novo, **When** o usuário entra na mesma conta, **Then** todos os dados
   (lançamentos, contas, categorias, grupos, metas) são baixados.
6. **Given** o usuário logado, **When** ele sai da conta, **Then** o app pergunta se deve manter ou apagar
   os dados deste aparelho.

---

### User Story 8 - Privacidade, segurança e controle dos dados (Priority: P3)

Como usuário, quero proteger o app com bloqueio e ter controle total sobre meus dados.

**Why this priority**: requisito de confiança para dados financeiros; complementa as demais histórias.

**Independent Test**: ativar bloqueio por biometria, enviar o app para segundo plano, voltar e confirmar
que é exigida autenticação; exportar backup completo e restaurá-lo em instalação limpa.

**Acceptance Scenarios**:

1. **Given** o bloqueio ativado, **When** o app é aberto ou volta do segundo plano após o tempo
   configurado (padrão 1 minuto; opções: imediatamente, 30 s, 1 min, 5 min, 15 min), **Then** exige biometria ou o bloqueio de tela do aparelho.
2. **Given** a opção "Ocultar valores", **When** ativada, **Then** todos os valores monetários são
   mascarados até o usuário tocar para revelar.
3. **Given** as configurações, **When** o usuário pede "Backup completo", **Then** é gerado um arquivo com
   todos os dados que pode ser restaurado depois no próprio app; o usuário escolhe proteger o arquivo
   com senha (criptografado) ou gerá-lo aberto, caso em que o app avisa que o arquivo contém dados
   financeiros sensíveis. Ao restaurar um backup protegido, a senha é pedida; com senha errada nada é
   alterado. Se já houver dados no app, o app pergunta "substituir tudo" (exige dupla confirmação) ou
   "mesclar" (acrescenta lançamentos ausentes ignorando duplicados e mescla cadastros pelo nome); com
   conta ativa, o resultado é sincronizado para a nuvem e os demais aparelhos.
4. **Given** um usuário logado, **When** ele pede "Excluir minha conta", **Then** após confirmação dupla
   todos os dados na nuvem e no aparelho são apagados.
5. **Given** o app, **When** for listado na tela de apps recentes do Android, **Then** o conteúdo
   financeiro não aparece na miniatura.
6. **Given** o app com dados, logado ou não, **When** o usuário pede "Apagar todos os dados deste
   aparelho" e confirma duas vezes, **Then** lançamentos, cadastros, configurações e histórico de
   importações deste aparelho são apagados; se houver conta na nuvem, a sessão é encerrada e os dados
   na nuvem permanecem (para apagá-los, usar "Excluir minha conta").

---

### Edge Cases

- Lançamento com entrada e saída preenchidas ao mesmo tempo: o formulário só permite um tipo por
  lançamento (Entrada, Saída ou Transferência); a importação aceita ambos e os trata como dois valores
  no mesmo registro, mantendo compatibilidade com a planilha.
- Transferência com origem igual ao destino: bloqueada com mensagem.
- Transferência importada da planilha como duas linhas (TRANSF SAIDA em uma conta e TRANSF ENTRADA em
  outra): ambas são mantidas como lançamentos de transferência e continuam fora do Resultado (mesmo
  formato das transferências criadas no app, porém sem vínculo obrigatório entre as duas linhas, já que
  a planilha não as identifica como par).
- Lançamento em categoria do tipo "transferência" (ex.: "TRANSF ENTRADA"/"TRANSF SAIDA") mesmo sem
  valor nos campos de transferência: tratado como transferência (fora do Resultado); o valor da coluna
  Entrada conta como transferência recebida e o da coluna Saída como enviada (Transferido e saldo).
- Valores muito grandes (até R$ 999.999.999,99) e centavos: somas sem erro de arredondamento.
- Data futura: permitida (lançamentos agendados), sinalizada visualmente como "futuro"; entra
  normalmente em todos os totais, gráficos, regra 50/30/20 e alertas do período que contém a data, mas
  não no saldo atual da conta até a data chegar.
- Ano bissexto e virada de mês/ano: filtros e gráficos corretos (ex.: 29/02/2028, 31/12 → 01/01).
- Fuso horário: datas são datas de calendário, sem hora; nunca mudam de dia por fuso.
- Arquivo de importação grande (≥ 50.000 linhas): importação com progresso, cancelável, sem travar a UI.
- Planilha com cabeçalho em linha diferente da primeira, ou abas de resumo: aba ignorada e listada.
- Conta/categoria renomeada: lançamentos antigos passam a exibir o novo nome.
- Armazenamento cheio ou falha ao salvar: o app avisa e não perde o que o usuário digitou.
- Sessão da nuvem expirada: dados continuam locais; o app pede novo login sem bloquear o uso.
- Primeira abertura sem dados: telas exibem estados vazios com chamada para criar lançamento ou importar
  planilha (não há dados de exemplo/demonstração).

## Requirements *(mandatory)*

### Functional Requirements

**Lançamentos**

- **FR-001**: Usuários MUST poder criar lançamentos do tipo Entrada, Saída e Transferência com: data,
  conta, descrição, categoria, subcategoria (opcional), valor, grupo e observação (opcional);
  transferências exigem conta de origem e conta de destino.
- **FR-001a**: Uma transferência criada no app MUST ser gravada como dois lançamentos vinculados pelo
  mesmo identificador de transferência: um com valor de transferência de saída na conta de origem e outro
  com valor de transferência de entrada na conta de destino, cada um apontando o outro lado como conta
  vinculada. Os dois MUST ser criados, editados, sincronizados e excluídos juntos (nunca fica um lado
  sozinho) e aparecem como um único item na lista; na exportação CSV, saem como duas linhas.
- **FR-002**: O sistema MUST validar: data obrigatória, descrição obrigatória (1–140 caracteres), valor
  maior que zero, conta ativa; e informar o erro no campo correspondente.
- **FR-003**: Usuários MUST poder editar, duplicar e excluir lançamentos; exclusão exige confirmação e
  oferece "Desfazer" por pelo menos 5 segundos.
- **FR-004**: O sistema MUST sugerir categoria e grupo com base em lançamentos anteriores com descrição
  semelhante: usa a classificação do lançamento mais recente cuja descrição normalizada (sem
  maiúsculas/acentos) seja igual à digitada ou, se não houver, que comece com as mesmas 3 primeiras
  palavras; sem correspondência, não sugere.
- **FR-005**: Todos os valores MUST ser exibidos em reais no formato pt-BR (`R$ 1.234,56`) e datas no
  formato `dd/mm/aaaa`; a digitação de valores MUST aceitar vírgula decimal.

**Período e visão geral**

- **FR-006**: O sistema MUST oferecer um filtro global de período (mês: Todos/Janeiro…Dezembro; ano:
  Todos/anos com dados) aplicado a todas as telas e lembrado entre sessões. Combinações válidas:
  mês + ano, "Todos os meses" + ano, e "Todos os meses" + "Todos os anos". A combinação mês específico +
  "Todos os anos" MUST NOT existir: ao escolher um mês com ano "Todos", o ano mais recente com dados (ou o
  ano atual, se não houver dados) é selecionado; ao mudar o ano para "Todos", o mês volta para "Todos".
- **FR-007**: O sistema MUST calcular para o período: Receitas (soma das entradas não-transferência),
  Despesas (soma das saídas não-transferência), Resultado (Receitas − Despesas), Transferido (soma das
  transferências recebidas) e quantidade de lançamentos. Lançamentos com data futura dentro do período
  MUST ser incluídos nesses cálculos.
- **FR-008**: Um lançamento MUST ser considerado transferência quando for do tipo Transferência, tiver
  valor de transferência de entrada/saída, ou pertencer a uma categoria do tipo "transferência" (na lista sugerida: "TRANSF ENTRADA" e
  "TRANSF SAIDA"; renomear a categoria não muda o cálculo);
  transferências MUST ficar fora de Receitas, Despesas, Resultado, gráficos de categoria e regra 50/30/20.
- **FR-009**: O sistema MUST exibir gráfico mensal de receitas × despesas (12 meses do ano selecionado
  ou do ano mais recente com dados), gráfico de rosca das despesas por categoria (7 maiores + "Outras")
  e ranking das 8 maiores categorias de despesa.

**Consulta**

- **FR-010**: Usuários MUST poder filtrar lançamentos por texto da descrição (sem diferenciar
  maiúsculas e acentos), conta, categoria, grupo, mês e intervalo de datas, combinados entre si e com o
  período global.
- **FR-011**: Usuários MUST poder ordenar por data, entrada ou saída (crescente/decrescente).
- **FR-012**: O sistema MUST exibir, para o filtro atual, quantidade e totais de entradas, saídas e
  saldo (sem transferências).

**Contas, categorias e grupos**

- **FR-013**: Usuários MUST poder criar, renomear, arquivar e excluir contas, com saldo inicial, tipo
  (corrente, poupança, investimento, carteira, cartão/outros), cor e ícone.
- **FR-014**: Usuários MUST poder criar, renomear, arquivar e excluir categorias e subcategorias, e
  associar um grupo padrão e um tipo (receita, despesa, transferência ou ambos) a cada categoria.
- **FR-014a**: O formulário de lançamento MUST listar apenas categorias compatíveis com o tipo do
  lançamento (Saída: despesa/ambos; Entrada: receita/ambos; Transferência: transferência). A importação
  MUST aceitar qualquer combinação de tipo e categoria (sem rejeitar linhas), e a edição de um lançamento
  importado com combinação incompatível mantém a categoria atual até o usuário trocá-la.
- **FR-015**: Usuários MUST poder gerenciar grupos e indicar a qual faixa da regra 50/30/20 cada grupo
  pertence (Necessidades, Desejos, Futuro ou nenhuma). Padrão: Necessidades → Necessidades;
  Dívida → Necessidades; Desejos → Desejos; Futuro financeiro → Futuro; demais → nenhuma.
- **FR-016**: Excluir conta/categoria/grupo em uso MUST exigir a escolha de um destino para os
  lançamentos vinculados; arquivar MUST preservar o histórico.
- **FR-017**: O sistema MUST oferecer, na primeira abertura, a carga das listas sugeridas do documento
  de referência: contas (Banco do Brasil, Itaú, CEF 1, CEF 2, Sicredi, Inter, Nubank, Mercado Pago,
  Honda, C6 Bank), 22 categorias (Poupança e Investimentos, Receitas, TRANSF ENTRADA, TRANSF SAIDA,
  Alimentação, Dívidas e Ônus Reais, Não Classificado, Saúde, Transporte, Compras Pessoais, Despesas
  Gerais, Pagamentos a Terceiros, Contas Essenciais, Cartão de Crédito, Despesas Bancárias, Lazer e
  Bem-estar, Moradia, Impostos e Taxas, Doações e Ajuda Familiar, Educação, Reembolsos, Saques) e
  9 grupos (Futuro financeiro, Transferência, Necessidades, Receita, A classificar, Desejos,
  Patrimonial, Dívida, Reembolso). Tipo inicial de cada categoria sugerida (editável): **receita** —
  Receitas, Reembolsos; **transferência** — TRANSF ENTRADA, TRANSF SAIDA; **ambos** — Poupança e
  Investimentos, Não Classificado, Pagamentos a Terceiros, Saques, Doações e Ajuda Familiar;
  **despesa** — Alimentação, Dívidas e Ônus Reais, Saúde, Transporte, Compras Pessoais, Despesas Gerais,
  Contas Essenciais, Cartão de Crédito, Despesas Bancárias, Lazer e Bem-estar, Moradia, Impostos e
  Taxas, Educação.
- **FR-018**: O sistema MUST calcular por conta e por período: entradas, saídas, transferências
  recebidas e enviadas, resultado e quantidade; e o saldo atual da conta = saldo inicial + entradas −
  saídas + transferências recebidas − transferências enviadas (todo o histórico até hoje, inclusive;
  lançamentos com data futura ficam de fora do saldo atual, mas entram nos valores do período).

**Regra 50/30/20 e alertas**

- **FR-019**: O sistema MUST calcular a regra 50/30/20 sobre as Receitas do período usando apenas
  saídas não-transferência, comparando com metas configuráveis (padrão 50/30/20; Necessidades e
  Desejos atingem a meta quando ≤ meta, Futuro quando ≥ meta).
- **FR-020**: O sistema MUST gerar os alertas descritos na User Story 6, cenário 3.
- **FR-021**: O sistema MUST permitir detalhar uma categoria em subcategorias com valor e percentual.

**Importação e exportação**

- **FR-022**: O sistema MUST importar arquivos .xlsx, .xls e .csv seguindo as regras da User Story 4
  (abas compatíveis, mapeamento por nome de coluna, formatos de data e valor, padrões e linhas ignoradas).
- **FR-023**: A importação MUST oferecer os modos "acrescentar (sem duplicados)" e "substituir tudo" e
  apresentar um resumo (abas lidas/ignoradas, importados, duplicados ignorados, linhas sem data,
  contas/categorias criadas) antes de confirmar.
- **FR-023a**: O sistema MUST permitir desfazer apenas a última importação feita no modo "acrescentar",
  com confirmação, removendo os lançamentos que ela criou e os cadastros criados por ela que não estejam
  em uso; o desfazer MUST ser sincronizado como exclusões. Importações "substituir tudo" não podem ser
  desfeitas (o app recomenda gerar backup antes).
- **FR-024**: O sistema MUST exportar a lista filtrada em CSV (`;`, UTF-8 com BOM, colunas da User
  Story 4) e em XLSX, via compartilhamento do Android ou salvamento em arquivo.
- **FR-025**: O sistema MUST gerar backup completo e restaurá-lo, incluindo lançamentos, cadastros e
  configurações. A proteção por senha é opcional: com senha, o arquivo MUST ser criptografado e só
  restaurável com ela (senha não recuperável, sem cópia guardada pelo app); sem senha, o app MUST exibir
  aviso de que o arquivo contém dados sensíveis antes de gerar.
- **FR-025a**: Ao restaurar um backup com dados já existentes, o app MUST perguntar a cada vez o modo:
  "substituir tudo" (dupla confirmação; os dados atuais são trocados pelos do backup) ou "mesclar"
  (acrescenta lançamentos ausentes ignorando duplicados pela mesma regra da importação e mescla
  cadastros pelo nome normalizado, FR-030a). Com conta ativa, o resultado MUST ser sincronizado: no
  modo "substituir tudo", registros que não estão no backup são propagados como exclusões. Restauração
  com falha ou cancelada MUST NOT alterar nada.
- **FR-026**: O sistema MUST NOT incluir, gerar ou oferecer dados de exemplo/demonstração; todo
  lançamento vem do usuário (digitado, importado ou restaurado de backup).

**Nuvem e sincronização**

- **FR-027**: O app MUST funcionar 100% sem conta e sem internet; a conta na nuvem é opcional.
- **FR-028**: Usuários MUST poder entrar com e-mail (código de verificação de 6 dígitos enviado por
  e-mail e digitado no app; não há link de login) ou conta Google, e sair da conta. O código MUST
  expirar e poder ser reenviado; código errado ou expirado mostra mensagem e não bloqueia o uso local.
- **FR-029**: Com conta ativa, o sistema MUST sincronizar automaticamente lançamentos, contas,
  categorias, subcategorias, grupos e as metas 50/30/20 entre aparelhos, em segundo plano, quando
  houver conexão. Tema, bloqueio, tempo de bloqueio, ocultar valores e período global são
  configurações deste aparelho e não são sincronizados.
- **FR-030**: Conflitos MUST ser resolvidos por registro, prevalecendo a alteração mais recente;
  exclusões MUST ser propagadas e nunca ressuscitar registros.
- **FR-030a**: Contas, categorias, grupos (por usuário) e subcategorias (por categoria) MUST ter nome
  único após normalização (sem diferenciar maiúsculas, acentos e espaços nas pontas). Ao sincronizar,
  cadastros de aparelhos diferentes com o mesmo nome normalizado MUST ser mesclados automaticamente em
  um único registro, e os lançamentos vinculados são reapontados para ele, sem perda nem duplicação.
- **FR-031**: O sistema MUST exibir o estado da sincronização e a data/hora da última sincronização
  bem-sucedida, e permitir sincronizar manualmente.

**Privacidade e segurança**

- **FR-032**: Os dados no aparelho MUST ser armazenados criptografados; na nuvem, cada usuário MUST
  acessar somente os próprios dados.
- **FR-033**: Usuários MUST poder ativar bloqueio do app por biometria ou bloqueio de tela do aparelho,
  com tempo de bloqueio configurável: imediatamente, 30 segundos, 1 minuto (padrão), 5 minutos ou
  15 minutos em segundo plano antes de exigir novo desbloqueio. Abrir o app do zero sempre exige
  desbloqueio quando o bloqueio está ativo.
- **FR-034**: Usuários MUST poder ocultar valores na tela e o conteúdo MUST ser protegido na tela de
  apps recentes.
- **FR-035**: Usuários logados MUST poder excluir a conta e todos os dados (nuvem + aparelho).
- **FR-035a**: Qualquer usuário, logado ou não, MUST poder "Apagar todos os dados deste aparelho" com
  dupla confirmação (User Story 8, cenário 6); a ação apaga o banco local e as preferências (exceto o
  identificador do aparelho) e encerra a sessão, sem apagar dados da nuvem.
- **FR-036**: O sistema MUST NOT enviar descrições, valores ou nomes de contas a serviços de terceiros
  (analytics, relatórios de erro).

**Experiência**

- **FR-037**: A interface MUST estar em português do Brasil, suportar tema claro/escuro, fonte ampliada
  e leitor de tela (TalkBack), com descrições acessíveis em gráficos e ícones.
- **FR-038**: A navegação principal MUST ter: Visão geral, Lançamentos, Contas, Categorias/50-30-20 e
  Mais (Importar/Exportar, Cadastros, Conta e sincronização, Segurança, Sobre); o botão de novo
  lançamento MUST estar acessível com um toque a partir das telas principais.

### Key Entities *(include if feature involves data)*

- **Usuário**: dono dos dados; identificado pela conta na nuvem (opcional). Possui configurações
  sincronizadas (metas 50/30/20) e configurações por aparelho (período global, tema, bloqueio, tempo
  de bloqueio, ocultar valores).
- **Conta**: conta bancária/carteira do usuário. Atributos: nome, tipo, saldo inicial, cor, ícone,
  arquivada, ordem. Relaciona-se com vários lançamentos.
- **Categoria**: classificação de despesa/receita. Atributos: nome, tipo (receita, despesa,
  transferência, ambos — define em quais tipos de lançamento ela aparece no formulário), grupo padrão,
  arquivada. Possui várias **Subcategorias** (nome).
- **Grupo**: classificação para análise. Atributos: nome, faixa 50/30/20 (Necessidades, Desejos,
  Futuro ou nenhuma).
- **Lançamento**: data, tipo (Entrada, Saída, Transferência), conta, conta vinculada (transferências),
  descrição, categoria, subcategoria, valor de entrada, valor de saída, valor de transferência de
  entrada, valor de transferência de saída, grupo, observação, origem (manual, importação),
  importação de origem (quando veio de importação), identificador de transferência (liga os dois lados
  de uma transferência criada no app),
  datas de criação/alteração e marca de exclusão (para sincronização).
- **Importação**: registro de cada importação (arquivo, data, modo, totais, cadastros criados),
  permitindo desfazer a última importação no modo "acrescentar" (FR-023a).
- **Unicidade de cadastros**: Conta, Categoria e Grupo são únicos por usuário e Subcategoria é única
  por categoria, sempre pelo nome normalizado (sem diferenciar maiúsculas, acentos e espaços nas
  pontas). Essa chave é usada para mesclar cadastros na sincronização e na importação.
- **Estado de sincronização**: por registro, indica se está pendente de envio e quando foi alterado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Um usuário registra um novo lançamento em até 15 segundos (do toque em "Novo" ao
  "Salvo"), em teste com 5 pessoas.
- **SC-002**: 100% dos indicadores (receitas, despesas, resultado, transferido, 50/30/20, totais por
  conta e categoria) coincidem, ao centavo, com os valores calculados pelo protótipo de referência para
  o mesmo conjunto de dados, exceto nas divergências decididas e registradas em
  `docs/referencia/README.md` (ex.: valor nas colunas Entrada/Saída de categoria de transferência).
- **SC-003**: Uma planilha com 10.000 lançamentos no modelo "Finanças Pessoal" é importada em menos de
  30 segundos em um aparelho intermediário, com 0 lançamentos válidos perdidos.
- **SC-004**: O CSV exportado abre corretamente (acentos, colunas e valores) no Excel em português sem
  nenhum ajuste manual.
- **SC-005**: O app abre e mostra a visão geral em menos de 2 segundos e os filtros respondem em menos
  de 300 ms com 10.000 lançamentos.
- **SC-006**: Alterações feitas em um aparelho aparecem em outro aparelho da mesma conta em até
  1 minuto quando ambos estão online e o app está aberto no aparelho que recebe; ao abrir o app, a
  sincronização começa imediatamente; com o app em segundo plano, em até 15 minutos.
- **SC-007**: Nenhuma perda ou duplicação de dados em 100 ciclos automatizados de edição offline,
  conflito e reconexão.
- **SC-008**: 90% dos usuários de teste conseguem, sem ajuda, importar sua planilha e identificar a
  maior categoria de despesa do mês.
- **SC-009**: Todas as telas passam na verificação de acessibilidade (contraste, rótulos, alvos de
  toque) sem pendências críticas.

## Assumptions

- O app é exclusivo para Android (smartphones; tablets funcionam em layout adaptativo, sem otimização
  dedicada na v1).
- Moeda única: Real (BRL). Multimoeda está fora do escopo da v1.
- O modelo de dados preserva os campos da planilha de referência (incluindo entrada/saída e
  transferência entrada/saída no mesmo registro) para garantir importação sem perda.
- Uso individual: uma conta na nuvem por pessoa; compartilhamento familiar fica para versão futura.
- Login sem senha (código de verificação por e-mail) e Google são suficientes; não haverá cadastro com senha
  própria na v1.
- Resolução de conflitos "última alteração vence" por registro é aceitável para uso pessoal.
- Fora do escopo da v1: integração bancária automática (Open Finance), leitura de SMS/notificações,
  orçamento por categoria com limites mensais, lançamentos recorrentes/parcelados, metas de economia,
  widgets de tela inicial, anexos de comprovantes e dados de exemplo/demonstração (removidos por decisão
  do produto). Itens candidatos a features futuras.
- A distribuição será pela Google Play (faixa de teste interno primeiro).
