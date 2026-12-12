# Spec 017: auditoria de UX/UI (heurísticas de Nielsen e WCAG)

**Criada em**: 2026-12-12 · **Status**: concluída

**Input**: auditoria de UX/UI como Product Designer sênior (heurísticas de Nielsen e acessibilidade), aceita pelo
mantenedor: "Eu quero que todos os pontos de atrito sejam corrigidos, aceito suas recomendações; comece com o top 3."

## Entrega 1: top 3 prioridades (v1.7.0)

### P1 Formulário de lançamento enxuto (H8, H6, WCAG 1.4.11)

- **Faixa da regra**: quando a categoria já define a faixa, uma linha compacta "Na regra 50/30/20: Necessidades" com
  "Mudar". As quatro opções aparecem quando a categoria pede a escolha em cada lançamento, quando falta escolher, ou
  ao tocar em "Mudar".
- **Modalidade** (à vista, parcelado, agendado): uma linha "Como" que abre as opções, no lugar do cartão com botões
  de escolha.
- **Campos vazios** mostram um exemplo apagado ("Ex.: Mercado").
- **Campo em foco** ganha uma linha de destaque embaixo, com contraste de pelo menos 3:1.

### P2 Relatórios com hierarquia (H8)

Os cartões passam a ficar em três blocos com título: **Visão geral** (totais, comparação, gráfico), **Para onde
foi** (categorias, contas, formas, receitas, maiores gastos, médias, regra) e **Próximos meses** (compromissos).

### P3 Contraste e status da regra (WCAG 1.4.11, H1)

- Barra de Desejos (âmbar) com pelo menos 3:1 contra o trilho.
- Rótulos do gráfico com no mínimo 11sp.
- No Início (e no bloco da regra dos relatórios), a faixa que passou da meta fica na cor de alerta, com o selo
  "acima da meta".

## Entrega 2: demais pontos de atrito (v1.8.0)

| # | Tela | Correção |
| --- | --- | --- |
| E1 | Primeira abertura | "Carteira (dinheiro)" entre as contas para escolher; aviso de que as 10 categorias entram junto |
| E2 | Início | Espaço no fim da rolagem para o botão + não cobrir o último lançamento |
| E3 | Início | Atalho "Pagar fatura" quando uma fatura vence em até 5 dias |
| E4 | Lista | Filtros ativos como fichas removíveis ("Alimentação ✕") |
| E5 | Lista | Toque longo na linha abre as mesmas ações do ⋮ |
| E6 | Contas | Lápis de editar com área de toque de 48dp: conferido, o botão já tem 48dp (área mínima do Material); sem mudança |
| E7 | Importar | Prévia em tabela das primeiras linhas interpretadas no ajuste das colunas |
| E8 | Sincronização | Explicações encurtadas, com o detalhe em "Como funciona" |

## Requirements

- **FR-001**: Nenhuma informação ou ação some: o que fica compacto continua a um toque.
- **FR-002**: Peças visuais novas em `ui/components`, uma por arquivo.
- **FR-003**: Contraste: textos ≥ 4,5:1; bordas de campo em foco e barras de dados ≥ 3:1.
