# Feature Specification: categorias ligadas à regra 50/30/20

**Created**: 2026-12-08 · **Status**: em andamento

**Input**: "Rever as telas e os termos de Categorias e Grupos, seus propósitos, cadastros e redundâncias, sem perder a
identidade visual. Cada elemento visual deve ser modularizado."

## Clarifications

### Session 2026-12-08

- Q: O "Grupo" pode sair das telas? → A: Sim.
- Q: Transferir para Poupança ou Investimento conta como Futuro? → A: Sim.
- Q: Todos os elementos visuais do projeto serão modularizados? → A: Sim, todos, e não só os repetidos.

## Termos

| Termo | Responde a | Exemplo |
| --- | --- | --- |
| Categoria | Com o quê? | Alimentação |
| Subcategoria (opcional) | Qual parte? | Mercado |
| Regra 50/30/20 | Que peso tem? | Necessidades, Desejos, Futuro ou Fora da regra |

## User Scenarios & Testing

### US1 - Regra na categoria e na transação (P1)

1. **Given** Alimentação em Necessidades, **When** a pessoa a escolhe numa saída, **Then** Necessidades fica marcada e
   pode ser trocada só naquela transação.
2. **Given** Cartão de Crédito sem regra definida, **When** a pessoa troca Alimentação por ele, **Then** nenhuma opção
   fica marcada, e salvar pede a escolha.
3. **Given** uma entrada ou transferência, **Then** a regra não é pedida.
4. **Given** o app iniciado vazio, **When** a pessoa registra uma saída, **Then** as quatro opções da regra aparecem.
5. **Given** lançamentos, planilhas, backups e arquivos de sincronização antigos, **Then** continuam valendo, com a
   mesma faixa da regra.

### US2 - Guardar dinheiro conta como Futuro (P1)

1. **Given** uma transferência de uma conta corrente para uma Poupança ou Investimento, **Then** o valor entra em
   Futuro e não em despesas.
2. **Given** uma transferência de volta, **Then** o valor sai de Futuro, que nunca fica negativo.
3. **Given** uma transferência entre duas contas de Poupança ou Investimento, **Then** nada muda na regra.

### US3 - Telas mais claras (P2)

1. **Given** a tela Categorias, **Then** as despesas aparecem separadas por faixa, e tocar numa categoria abre uma tela
   com nome, regra e subcategorias.
2. **Given** Entradas e saídas por conta, **Then** o período usa os mesmos botões da tela 50/30/20, e as contas sem
   movimento ficam juntas no fim.
3. **Given** a tela 50/30/20, **Then** a legenda fica ao lado da rosca quando couber.

## Requirements

- **FR-001**: As telas MUST NOT mostrar nem pedir o grupo. Substitui, nas telas, os FR-014 e FR-015 da spec 001.
- **FR-002**: O grupo MUST continuar gravado em cada lançamento, sem mudar banco, backup, planilha ou sincronização.
- **FR-003**: Uma saída MUST ter uma opção da regra; numa categoria sem regra definida, a pessoa escolhe.
- **FR-004**: O filtro da lista MUST usar a regra, e considerar só despesas.
- **FR-005**: Todo elemento visual do projeto MUST ser uma peça própria em `ui/components`, uma por arquivo, mesmo que só
  uma tela a use: barras, botões, campos, linhas, cartões, listas, gráficos, textos de seção, avisos e janelas. Cada
  peça usa as cores, fontes e cantos da spec 003.
- **FR-006**: As telas MUST só montar peças. O build MUST falhar quando uma tela usar um elemento do Material ou desenhar
  um gráfico diretamente; as telas antigas ficam numa lista de pendentes que só diminui.

## Success Criteria

- **SC-001**: Os totais da regra dos lançamentos existentes não mudam na US1.
- **SC-002**: Registrar uma saída numa categoria com regra definida não exige nenhum toque a mais.
- **SC-003**: No fim da spec, a lista de telas pendentes está vazia.
