# Feature Specification: visual e layout novos

**Created**: 2026-12-08 · **Status**: em andamento

**Input**: "Antes da próxima fatia preciso que o app adquira o visual e layout novo." Referência: canvas
"ContaCerta — telas do app", com Home (clara e escura), Nova transação, Relatórios, Regra 50/30/20, Contas e
sincronização, e o fluxo de navegação.

## User Scenarios & Testing

### User Story 1 - App com a identidade nova (P1)

1. **Given** qualquer tela, no tema claro ou escuro, **Then** cores, fontes e cartões seguem a referência.
2. **Given** a gaveta de apps do celular, **Then** o ContaCerta aparece com a logo própria.

### User Story 2 - Chegar a tudo a partir do Início (P1)

1. **Given** qualquer tela principal, **Then** a barra inferior mostra Início, Relatórios, botão +, 50/30/20 e Contas.
2. **Given** o Início, **Then** há saldo total, receitas e despesas do mês, ações rápidas (Entrada, Saída e
   Transferir), resumo 50/30/20 e últimas transações, cada um levando à tela correspondente.

### User Story 3 - Telas redesenhadas (P2)

Nova transação, Relatórios, Regra 50/30/20 e Contas seguem a referência, com os dados reais da pessoa.

## Requirements

- **FR-001**: Nenhuma função existente pode deixar de ser alcançável. O que a referência não mostra
  (lista completa com filtros, categorias, importação, exportação, segurança, Sobre) MUST ter um caminho visível.
- **FR-002**: Textos e contornos MUST manter o contraste WCAG AA. Onde a cor da referência não atinge, usa-se o
  tom mais próximo que atinge (ex.: botão com texto branco em #0B7D3E, e não #12A150).
- **FR-003**: As fontes MUST vir no app, sem buscar nada na internet.
- **FR-004**: A barra inferior desta spec substitui a do FR-038 da feature 001.
- **FR-005**: O app MUST NOT mostrar os valores de exemplo da referência, nem "automático" ou "Sincronizado" antes
  de isso ser verdade.
- **FR-006**: Em Relatórios, uma lista com barras (7 maiores categorias e "Outras", com percentual e valor)
  substitui a rosca e o ranking do FR-009 da feature 001. O gráfico mensal continua com os 12 meses do ano.
- **FR-007**: A sugestão da tela 50/30/20 leva a uma nova saída, e não a uma transferência como na referência:
  transferências entre contas próprias ficam fora da regra (FR-008 da feature 001).
- **FR-008**: A aba Contas mostra o saldo atual de cada conta. As entradas, saídas e transferências do período
  (US5-5 da feature 001) ficam em "Entradas e saídas por conta", aberta por ela. Enquanto a sincronização for manual,
  o cartão diz "atualização manual" e o botão, "Atualizar agora".
- **FR-009**: O período Semana vai de domingo a sábado, vale para todas as telas como os outros e é lembrado. Começa
  na semana atual ou, se o período anterior não inclui hoje, na primeira semana dele. O gráfico mensal mostra o ano do
  último dia da semana.
- **FR-010**: O período Personalizado usa as datas escolhidas num calendário, incluindo a primeira e a última. As setas
  andam a mesma quantidade de dias. Vale para todas as telas e é lembrado.
- **FR-011**: "Repetir todo mês" vale para entrada, saída e transferência. Regras:
  - o próximo lançamento é criado quando a data dele chega e o app é aberto; meses perdidos são completados;
  - ele copia o mais recente da série, então mudar o valor vale dali em diante;
  - o dia é mantido; num mês mais curto, vale o último dia (31/01, 28/02, 31/03);
  - só o mais recente da série fica marcado: desligar ou excluir esse lançamento encerra a repetição;
  - para ligar, a data precisa ser do último ano (ou futura);
  - dois aparelhos sincronizados criam o mesmo lançamento, sem duplicar.

## Funções novas da referência

Aprovadas pelo mantenedor em 2026-12-08, para depois das telas, cada uma em sua fatia: "Repetir todo mês" e os
períodos Semana e Personalizado. As regras estão em FR-009 a FR-011.

## Success Criteria

- **SC-001**: O mantenedor aprova cada fatia no próprio celular.
- **SC-002**: Todas as funções da v0.7.0 continuam acessíveis ao fim da última fatia.
