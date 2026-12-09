# Spec 009: importar planilhas em outros formatos (nível 1)

**Criada em**: 2026-12-09 · **Status**: em andamento

**Input**: "Pode fazer o nível 1, adicione a linguagem inglês ao reconhecimento." O nível 1 é o reconhecimento
automático, sem tela nova: o app entende sozinho planilhas de bancos e de outros apps, em português e em inglês.

## O que muda

| # | Hoje | Depois |
| --- | --- | --- |
| 1 | O cabeçalho precisa estar na primeira linha | O app procura o cabeçalho nas 20 primeiras linhas (extratos com logo, título ou período em cima) |
| 2 | Só os nomes do app (Data, Descrição, Entrada, Saída…) | Sinônimos em português e inglês: Histórico, Lançamento, Estabelecimento, Crédito, Débito, Banco; Date, Description, Payee, Amount, Debit, Credit, Category, Account… |
| 3 | Valor só em colunas Entrada e Saída | Uma coluna Valor/Amount com sinal (negativo = saída) ou com uma coluna D/C, Tipo ou Type que diz o sentido; valores com sufixo D/C |
| 4 | A coluna de data precisa se chamar Data | Sem nome reconhecido, a data é achada pelo conteúdo das primeiras linhas |
| 5 | Datas dd/mm/aaaa e aaaa-mm-dd | Também mm/dd/aaaa (decidido pelos dados; em caso de dúvida, inglês = mês primeiro), nomes de mês em português e inglês (10/mar/2026, 10 de março de 2026, Mar 10, 2026), data com hora |
| 6 | Valores no padrão brasileiro | Também 1,234.56, $, US$, €, £, USD, BRL e EUR, menos no fim (45,00-) |

## Requirements

- **FR-001**: Uma aba é lida se tem uma data (pelo nome ou pelo conteúdo) e uma descrição ou uma coluna de valor.
- **FR-002**: Planilhas no formato do próprio app continuam sendo lidas exatamente como antes.
- **FR-003**: Com uma coluna de valor única, valor negativo, tipo D/Débito/Debit ou sufixo D vira saída; o resto, entrada.
- **FR-004**: Números ambíguos (1,234) seguem o idioma do cabeçalho: vírgula decimal em português, milhar em inglês.

## Limites conhecidos

- Fatura de cartão em que a compra vem positiva e sem coluna de tipo é lida como entrada; o nível 2 (tela de
  mapeamento) resolve.
