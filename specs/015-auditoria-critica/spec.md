# Spec 015: auditoria crítica de interface e usabilidade

**Criada em**: 2026-12-11 · **Status**: concluída

**Input**: "Preciso de uma auditoria visual crítica de toda interface e usabilidade do app."

**Como foi feita**: as 82 telas dos testes de screenshot (claro, escuro, fonte em 200%, tablet e celular pequeno)
revisadas em folhas de contato, mais o uso real no emulador: criar, editar e salvar um lançamento, navegar pelas abas,
voltar, teclado e menus.

**Escolhas do mantenedor (2026-12-11)**: valor digitado a partir dos centavos; menu ≡ no topo de todas as abas.

## Achados e correções

| # | Gravidade | Achado | Correção |
| --- | --- | --- | --- |
| C1 | Crítico | Digitar "4590" no valor gravava **R$ 4.590,00** (era preciso digitar a vírgula). Na auditoria, um gasto de R$ 45,90 foi salvo 100 vezes maior | Valor digitado a partir dos centavos, como nos apps de banco: 4 → 0,04, 4590 → 45,90. Teclado só de números. Vale para o valor do lançamento, o saldo inicial da conta, o pagamento de fatura e a correção na importação |
| C2 | Crítico | Ao abrir "Novo lançamento", o valor não recebia o foco e o teclado não abria: o que se digitava se perdia | Lançamento novo abre com o foco no valor e o teclado numérico aberto |
| C3 | Alto | A tela Mais (sincronização, backup, categorias, planilhas, sobre) só era alcançável pelo ≡ do Início | ≡ no topo do Início, Relatórios, 50/30/20 e Contas |
| A1 | Médio | O topo do Início repetia o mês que o cartão de saldo já mostra (e passou a poder trocar) | O topo mostra o dia de hoje: "Sexta-feira, 11 de dezembro" |
| A2 | Médio | As últimas transações do Início tinham siglas ("AL", "NC") que não dizem nada e não existem na lista | Ícone do tipo (entrada, saída, transferência), o mesmo das ações rápidas |
| A3 | Médio | Ícone ⇅ sozinho no topo de Contas para reordenar: ambíguo | Botão com texto "Mudar a ordem das contas", junto dos outros botões da tela |
| A4 | Médio | Mensagens de erro eram parágrafos vermelhos grandes e soltos (sincronização, formulário, metas) | Aviso com fundo de erro e ícone, igual em todo o app |
| A5 | Médio | Fonte em 200%: rótulos do gráfico cortados para 1 caractere ("1", "8") | Menos rótulos, cada um com a largura do grupo de barras e o texto inteiro |
| A6 | Médio | Fonte em 200%: o percentual no centro da rosca da regra vazava do anel | O texto do anel amplia só até 130% |
| A7 | Baixo | Faixa de períodos que rola cortava palavras secas nas bordas ("na", "Pers") | Bordas esmaecem quando há mais opções para aquele lado |
| A8 | Baixo | "Transf. recebidas/enviadas": abreviação | "Transferências recebidas/enviadas" |
| A9 | Baixo | Cartão fixo "Funciona sem internet" no fim de Contas: ruído, a sincronização já diz isso | Removido |

## Fora desta entrega

- A lista sugerida cria 10 bancos com saldo zero; quem usa só dois vê oito contas paradas. Arquivar é possível, mas
  uma escolha dos bancos na primeira abertura seria melhor (decidir com o mantenedor).
- Na lista de lançamentos, o detalhe corta a conta quando a categoria é longa.

## Requirements

- **FR-001**: Todo campo de dinheiro MUST aceitar só dígitos e mostrar o valor a partir dos centavos; apagar MUST
  remover um dígito por vez.
- **FR-002**: Editar um lançamento MUST mostrar o valor salvo e não abrir o teclado sozinho.
- **FR-003**: As peças novas ficam em `ui/components`, uma por arquivo.
