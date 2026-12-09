# Spec 008: primeiro uso, títulos da regra e parcelas

**Criada em**: 2026-12-09 · **Status**: em andamento

**Input**: "A área de parcelamento deve aceitar apenas números. A regra 50/30/20 deve ter os títulos editáveis. Ao
entrar pela primeira vez no app, a lista sugerida deve ter uma tela mais amigável, de acordo com a identidade visual,
contas dos 10 principais bancos populares brasileiros e 5 categorias de entrada e 5 de saída. O importar planilha deve
aceitar outras formatações, mapeando-as e corrigindo para o sistema (com sugestões)."

## Itens

| # | Onde | Hoje | Depois |
| --- | --- | --- | --- |
| 1 | Parcelas | O campo abre o teclado de letras e só descarta o que não é número | Teclado numérico; só aceita de 2 a 99 |
| 2 | Regra 50/30/20 | Necessidades, Desejos e Futuro com nomes fixos | Cada faixa com nome editável na tela de Metas; o nome vale em todo o app e nos outros aparelhos; vazio volta ao padrão |
| 3 | Primeira abertura | Título, texto e dois botões soltos | Logo, apresentação em cartão de destaque, prévia do que vem na lista sugerida e duas opções em cartões |
| 4 | Lista sugerida | 10 contas da planilha de referência (CEF 1, CEF 2, Honda…) e 22 categorias | 10 bancos populares e 5 categorias de saída e 5 de entrada |
| 5 | Importar planilha | Só o modelo do app | Sugestões de robustez, para decisão (fora desta entrega) |

### Lista sugerida

- **Contas** (conta corrente, cor de cada banco): Nubank, Itaú, Bradesco, Banco do Brasil, Caixa, Santander, Inter,
  C6 Bank, Mercado Pago, PicPay.
- **Saídas**: Moradia, Alimentação e Transporte (Necessidades), Lazer (Desejos), Investimentos (Futuro). Assim as três
  faixas da regra já têm onde lançar.
- **Entradas**: Salário, Renda extra, Rendimentos, Vendas, Reembolsos.
- As categorias internas de transferência continuam sendo criadas, sem aparecer na lista.

## Requirements

- **FR-001**: O campo de parcelas MUST abrir o teclado numérico e aceitar só dígitos.
- **FR-002**: Os nomes das faixas MUST ter de 1 a 20 caracteres; vazio volta ao nome padrão.
- **FR-003**: Os nomes MUST viajar na sincronização; o formato do arquivo sobe para 5, para que um app antigo não os apague.
- **FR-004**: A lista sugerida MUST criar 10 contas e 10 categorias visíveis (5 de cada tipo).
- **FR-005**: A tela de primeira abertura MUST seguir as cores, fontes e cantos da spec 003 e caber em 360 dp com a fonte ampliada.
