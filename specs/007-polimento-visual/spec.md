# Feature Specification: polimento visual

**Created**: 2026-12-09 · **Status**: concluída

**Input**: "Estranhei um pouco as animações e principalmente quando eu volto das telas. Precisa-se de uma auditoria visual e
crítica para polimento das animações, elementos textuais, gráficos, botões e suas ações. Foque no UI/UX design e mantenha a
identidade visual."

## Auditoria (2026-12-09)

| # | Onde | Problema | Correção |
| --- | --- | --- | --- |
| 1 | Navegação | Ao voltar, as duas telas aparecem sobrepostas e semitransparentes | Cada tela com fundo opaco; abrir e voltar deslizam a tela inteira, sem esmaecer |
| 2 | Abas | Trocar de aba deslizava como se fosse uma tela nova | Entre abas, só um esmaecer rápido |
| 3 | Contas | O cartão mostrava saldo R$ 0,00 e a fatura logo abaixo | À direita, o que falta pagar; embaixo, o vencimento ou "Sem compras" |
| 4 | Conta | "Cartão / outros" ao lado de "Cartão de crédito"; saldo inicial no cartão sem efeito | "Outros"; o cartão não pede saldo inicial |
| 5 | Faturas | Todas as faturas com botão principal; sem total; sem confirmação ao pagar | Resumo no topo, botão principal só na mais antiga, aviso "Pagamento registrado" |
| 6 | Relatórios | Formas de transação com visual diferente das categorias | Mesmo visual: nome, percentual, valor e barra |
| 7 | Lista | Selo "futuro" grande, maior que o texto | Selo pequeno, como os outros do app |
| 8 | Formulário | Valor sem separador de milhar enquanto se digita | "15.000" já ao digitar |
| 9 | Parcelas | Janela de escopo com descrições vazias e todas as opções em vermelho | Cada opção explicada; só "Todas" em vermelho ao excluir |
| 10 | Gesto de voltar | A tela encolhia num cartão enquanto o dedo arrastava | A tela acompanha o dedo, deslizando inteira, como no botão voltar |
| 11 | Escolher período | Mês e Ano colados um no outro | Espaço entre os dois |
| 12 | Lista de um banco | Abria só com "Filtros (1)", sem dizer qual banco nem os totais | Nome do banco no título, período igual ao de Relatórios e entradas, saídas e resultado no topo |
| 13 | Extrato do banco | Não mostrava quanto há na conta hoje | Cartão de destaque com o saldo atual (no cartão de crédito, o valor em aberto) e, embaixo, entradas, saídas e resultado do período |
| 14 | Botões de período | Cinco pílulas soltas que rolavam para o lado e cortavam "Personalizado" | Controle segmentado numa só faixa, com o indicador deslizando até a opção escolhida; só rola quando a tela ou a fonte não comportam |
| 15 | Busca | Campo padrão do Material, com rótulo que sobe e borda fina, diferente do resto do app | Caixa própria em pílula, nas cores do app, com lupa, texto de exemplo e botão de limpar que aparece ao digitar |
| 17 | Formulário | Entrada, Saída e Transferência numa faixa com outro visual, logo acima da faixa de Forma de transação | Mesma faixa segmentada em todo o app; com até quatro opções, o texto encolhe com a fonte ampliada em vez de rolar |
| 16 | Telas grandes e deitadas | Em tablet ou celular deitado, o conteúdo esticava de ponta a ponta e a barra inferior espalhava as abas | Conteúdo centralizado com largura máxima de leitura; barra inferior com as abas agrupadas no centro; telas testadas em celular pequeno, deitado e tablet |

## Requirements

- **FR-001**: Nenhuma transição MUST mostrar duas telas sobrepostas e semitransparentes.
- **FR-002**: Cada correção MUST manter cores, fontes, cantos e espaçamentos da spec 003.
- **FR-003**: O extrato de um banco MUST mostrar o saldo atual da conta, que não depende do período escolhido.
- **FR-004**: Os cinco modos de período MUST caber numa faixa em telas a partir de 360 dp com a fonte normal, sem cortar texto.
- **FR-005**: A busca MUST usar a caixa própria em todo o app, com rótulo acessível para leitores de tela.
- **FR-006**: Em larguras acima de 600 dp, o conteúdo das telas MUST ficar centralizado com largura máxima; nada MUST ser cortado em celular deitado.
