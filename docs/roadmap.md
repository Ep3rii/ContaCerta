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
| [002 Sincronização por arquivo](../specs/002-sync-arquivo-nuvem/tasks.md) | Pronta; falta confirmar no celular (Drive em segundo plano) e testar OneDrive e Dropbox |
| [003 Visual novo](../specs/003-visual-novo/tasks.md) | Concluída |
| [004 Código limpo](../specs/004-codigo-limpo/tasks.md) | Concluída |
| [005 Categorias e regra 50/30/20](../specs/005-categorias-e-regra/tasks.md) | Concluída |
| [006 Formas de transação e visual próprio](../specs/006-transacoes-e-visual/tasks.md) | Concluída |
| [007 Polimento visual](../specs/007-polimento-visual/spec.md) | Concluída |
| [014 Ajustes dos testadores](../specs/014-ajustes-dos-testadores/spec.md) | Concluída |
| [015 Auditoria crítica](../specs/015-auditoria-critica/spec.md) | Concluída |
| [016 Escolha dos bancos](../specs/016-escolha-dos-bancos/spec.md) | Concluída |
| [017 Auditoria de UX](../specs/017-auditoria-ux/spec.md) | Concluída |
| [018 Terceira auditoria visual](../specs/018-auditoria-visual-3/spec.md) | Concluída |
| [019 Organização das telas](../specs/019-organizacao-das-telas/spec.md) | Concluída |
| [020 Datas e Início](../specs/020-datas-e-inicio/spec.md) | Concluída |
| [021 Repetições e ajustes](../specs/021-repeticoes-e-ajustes/spec.md) | Concluída |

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

- [X] F5 Casos raros ao juntar os dois lados
- [X] F6 Sincronizar sozinho
- [X] F7 Avisos de problema
- [X] F8 Trocar de arquivo ou de senha e apagar o arquivo
- [ ] T165 Medir o desempenho com 10.000 lançamentos: roteiro e `node scripts/medir-desempenho.mjs` prontos e conferidos no emulador; falta rodar num celular conectado por USB

## Correção urgente: lançamentos que sumiam ao sincronizar

- [X] A última ação vale também para exclusões, com um relógio que não volta atrás
- [X] Aviso antes de apagar muitos lançamentos
- [X] Recuperar lançamentos excluídos
- [X] Versão nova do arquivo, que o app antigo não grava
- [X] Saldo inicial mantido ao juntar contas

## Entrega 4: relatórios, seletores e abertura

- [X] D1 Relatórios e gráfico seguem o período (US1)
- [X] D2 Seletor de lista próprio (US6)
- [X] D3 Calendário próprio para data e intervalo (US6)
- [X] D4 Tela de abertura (US6)
- [X] D5 Categorias separadas em entradas e saídas (US4)

## Entrega 5: formas, parcelas e cartão

- [X] D6 Banco versão 5, backup, sincronização formato 4 e planilha com os campos novos (FR-006, FR-007)
- [X] D7 Forma de transação e suas opções no formulário (US2)
- [X] D8 Parcelas: criar, editar e excluir; saldo só até hoje (US2, FR-004)
- [X] D9 Transferência sem categoria, com forma (US5)
- [X] D10 Cadastro do cartão de crédito e compra no crédito (US3)

## Entrega 6: faturas e animações

- [X] D11 Faturas na tela Contas (US3)
- [X] D12 Pagar fatura, inclusive em parte, e aviso de despesa em dobro (US3)
- [X] D13 Filtro e total por forma de transação
- [X] D14 Animações entre telas e nas listas (US6)
- [X] D15 Animações nas peças: botões, cartões, gráficos e valores (US6)

## Entrega 7: polimento visual

- [X] P1 Transições sem sobreposição e abas com esmaecer
- [X] P2 Cartão em Contas e na edição de conta
- [X] P3 Resumo, botões e confirmação nas faturas
- [X] P4 Relatórios: formas com o visual das categorias
- [X] P5 Lista, valor digitado e escopo das parcelas
- [X] P6 Gesto de voltar sem encolher a tela
- [X] P7 Espaço entre Mês e Ano
- [X] P8 Extrato do banco
- [X] P9 Saldo atual no extrato do banco
- [X] P10 Faixa segmentada para os modos de período
- [X] P11 Caixa de busca própria
- [X] P12 Telas grandes, deitadas e pequenas
- [X] P13 Auditoria visual no emulador em três tamanhos
- [X] P14 Tipo do lançamento na mesma faixa segmentada

## Entrega 8: primeiro uso e ajustes

[Spec 008](../specs/008-primeiro-uso-e-ajustes/spec.md).

- [X] Q1 Parcelas só com números
- [X] Q2 Nomes editáveis das faixas da regra, sincronizados
- [X] Q3 Lista sugerida com bancos populares e 5 + 5 categorias
- [X] Q4 Primeira abertura no visual do app
- [X] Q5 Importar planilhas em outros formatos: nível 1, reconhecimento automático em português e inglês ([spec 009](../specs/009-importar-planilhas-flexivel/spec.md))
- [X] Q6 Importar: ajuste das colunas quando o app não tem certeza, guardado para a próxima vez (nível 2, [spec 010](../specs/010-importar-mapeamento/spec.md))
- [X] Q7 Importar: revisar antes de gravar, corrigindo linhas e trocando categorias e contas novas por existentes (nível 3, [spec 011](../specs/011-importar-revisao/spec.md))

## Auditoria visual

- [X] V1 Auditoria completa no emulador, nos dois temas e com fonte ampliada ([spec 012](../specs/012-auditoria-visual/spec.md))
- [X] V2 Período só no topo (fora do painel de filtros) e despesas da regra num cartão
- [X] V3 Segunda auditoria: cartão, parcelas, transferência e faturas ([spec 013](../specs/013-auditoria-visual-2/spec.md))

## Entrega 9: ajustes pedidos pelos testadores

[Spec 014](../specs/014-ajustes-dos-testadores/spec.md)

- [X] T1 Voltar com gesto com um menu aberto não fecha mais o app (v1.3.1)
- [X] T2 Repetição por um prazo em meses (contrato de 6 meses ou 1 ano)
- [X] T3 Escolher o mês e o ano do resumo no Início
- [X] T4 Relatórios com comparação, receitas, contas, regra, maiores gastos, médias e compromissos
- [X] T5 Exportar o relatório completo em PDF ou planilha

## Entrega 10: auditoria crítica

[Spec 015](../specs/015-auditoria-critica/spec.md)

- [X] A1 Valor a partir dos centavos e teclado aberto no valor ao criar um lançamento
- [X] A2 Menu ≡ em todas as abas
- [X] A3 Início com o dia de hoje no topo e ícones do tipo nas últimas transações
- [X] A4 Avisos de erro iguais em todo o app, ordem das contas com texto, sem o cartão "Funciona sem internet"
- [X] A5 Fonte ampliada: rótulos do gráfico inteiros, rosca sem vazar e bordas da faixa de períodos

## Entrega 11: escolha dos bancos

- [X] B1 Primeira abertura com a escolha dos bancos que a pessoa usa ([spec 016](../specs/016-escolha-dos-bancos/spec.md))
- [X] B2 Conta inteira nas linhas da lista de lançamentos (v1.6.1)

## Entrega 12: auditoria de UX (heurísticas e acessibilidade)

[Spec 017](../specs/017-auditoria-ux/spec.md)

- [X] U1 Formulário enxuto: faixa compacta, modalidade em linha, exemplos e destaque do campo em foco
- [X] U2 Relatórios em três blocos com título
- [X] U3 Contraste da barra de Desejos e do gráfico, faixa acima da meta sinalizada no Início
- [X] U4 Demais pontos: carteira e categorias na primeira abertura, aviso de fatura e espaço do + no Início, fichas de
  filtro e toque longo na lista, prévia na importação e sincronização com "Como funciona"

## Entrega 13: terceira auditoria visual

[Spec 018](../specs/018-auditoria-visual-3/spec.md)

- [X] V1 Textos e cursor: "registrar o primeiro" no Início e cursor do valor depois do "0,00"
- [X] V2 Regra no Início e nos relatórios com o percentual sempre à direita e um ícone de alerta no lugar do selo
- [X] V3 Fonte em 200%: valor embaixo nos últimos lançamentos, "Mudar" embaixo da faixa, rótulos da barra do mesmo
  tamanho e ícones dos botões maiores
- [X] V4 Lista com o botão "Exportar" escrito e "Excluir" em vermelho no menu do lançamento

## Entrega 14: organização das telas

[Spec 019](../specs/019-organizacao-das-telas/spec.md)

- [X] N1 Barra inferior com a aba Lançamentos; extrato do banco em tela própria
- [X] N2 Regra 50/30/20 como vista de Relatórios
- [X] N3 Um período só para o app todo, o Início incluído; o app abre no mês atual
- [X] N4 Menu ≡ em dois grupos, sincronização fora da aba Contas
- [X] N5 Desfazer ao salvar um lançamento novo e simples

## Entrega 15: datas personalizadas e Início

[Spec 020](../specs/020-datas-e-inicio/spec.md)

- [X] P1 Menu ≡ sem "Exportar lançamentos"
- [X] P2 Datas personalizadas com De e Até, atalhos e "Aplicar" com o período
- [X] P3 Início sempre no mês de hoje, sem seletor de mês

## Entrega 16: repetições com os meses futuros

[Spec 021](../specs/021-repeticoes-e-ajustes/spec.md)

- [X] S1 Período já começa no mês, sem deslizar de "Tudo"
- [X] S2 Faixa da regra só depois da categoria, automática
- [X] S3 "Por quantos meses" com "Contando este" embaixo
- [X] S4 Repetições criadas de uma vez (prazo ou 12 meses), ligadas por série, com alcance ao editar e excluir

## Lançamento na Google Play

- [X] L1 Licença PolyForm Noncommercial 1.0.0: código visível, uso pessoal livre, venda só com autorização ([LICENSE.md](../LICENSE.md))
- [X] L2 [Política de privacidade](https://ep3rii.github.io/ContaCerta/privacidade/) e página do app no GitHub Pages
- [X] L3 Notas detalhadas em cada release ([notas de versão](notas-de-versao/))
- [X] L4 Kotlin 2.5 e Apache POI 6, com leitura de `.xls` testada no Android 8
- [X] L5 Página do app redesenhada, imagem de compartilhamento e README atualizado
- [ ] L6 Conta de desenvolvedor, ficha da loja e envio do AAB

## Outras pendências

O que depende do mantenedor, a dívida técnica e o histórico de decisões estão em
[pendências, decisões e estado atual](../pendencias.md).
