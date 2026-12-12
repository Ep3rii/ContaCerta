# Spec 021: repetições com os meses futuros e ajustes do formulário

**Criada em**: 2026-12-12 · **Status**: concluída

**Input**: pedidos do mantenedor depois da v1.11.0:

> O filtro de data sempre começa em tudo e se arrasta para o mês, o ideal era ele começar já no mês. Conta na regra
> 50/30/20 deveria ser automático, ao selecionar a categoria ele se encaixa em um dos 3 parâmetros. O "por quantos
> meses" (contando este) deve ficar logo abaixo, pois o "sem fim" fica quebrado em 2 linhas. Nos lançamentos de
> repetir todo mês acho melhor assumir logo os lançamentos futuros, mostrando e calculando logo […] para eu poder me
> planejar.

## R1 Período já começa no mês

Ao abrir uma aba, a faixa de períodos aparecia em "Tudo" (o valor padrão enquanto os dados carregavam) e deslizava
para "Mês". Agora cada tela já começa com o período em uso no app, sem animação de troca.

## R2 Faixa da regra automática

- A linha "Conta na regra 50/30/20 como" só aparece depois de escolher a categoria. Antes, as quatro opções ficavam
  à vista com o formulário vazio, como se fosse preciso escolher.
- Com a categoria escolhida, a faixa dela entra sozinha, numa linha compacta com "Mudar" (como desde a spec 017).
- As quatro opções só aparecem quando a categoria foi configurada para "Escolher em cada lançamento" (em Mais →
  Categorias), que é justamente o caso em que não há uma faixa fixa.

## R3 "Por quantos meses" com o apoio embaixo

O rótulo passa a ser "Por quantos meses", com "Contando este" em letra menor logo abaixo. O exemplo "Sem fim" cabe numa
linha.

## R4 Repetições com os meses futuros

### Antes

Só o lançamento mais recente da série tinha a marca de repetição; o mês seguinte era criado quando a data chegava.
Até lá, a lista, o Início e os relatórios não mostravam o que ainda viria.

### Agora

- **Ao salvar**, a série é criada inteira:
  - com prazo ("por 6 meses"), os 6 lançamentos;
  - sem fim, os 12 meses seguintes. A cada abertura do app, a série anda para manter 12 meses à frente.
- Os lançamentos futuros aparecem na lista com o selo "futuro" e contam nas receitas e despesas do mês deles, na
  regra 50/30/20 e nos relatórios. **O saldo atual das contas continua só com o que já aconteceu.**
- Todos os lançamentos de uma série ficam ligados por um **id de série**:
  - **Editar** um lançamento da série pergunta: **Só este** ou **Este e os próximos**. "Este e os próximos" leva
    valor, descrição, categoria, conta, forma e observação para os seguintes, e cada um mantém a própria data.
    Desligar "Repetir todo mês" com "Este e os próximos" encerra a série ali: os seguintes são excluídos.
  - **Excluir** pergunta: **Só este**, **Este e os próximos** (encerra a série) ou **Todos**.
  - Numa transferência que se repete, editar vale só para aquele mês; excluir oferece as três opções.
- Ids derivados do anterior, como antes: dois aparelhos criam os mesmos lançamentos, e a sincronização não duplica.

### Dados

- Banco versão 8: coluna `lancamentos.serie_id`, opcional (migração automática, sem perda).
- Arquivo de sincronização e backup no formato 7: um app antigo, ao regravar, perderia o id de série; ele passa a pedir
  atualização.
- Séries antigas continuam: o próximo lançamento criado já recebe o id de série. Os meses passados dessas séries
  ficam soltos, como estavam.

## Requirements

- **FR-001**: Nenhum lançamento futuro entra no saldo atual.
- **FR-002**: Editar ou excluir um lançamento de série sempre pergunta o alcance.
- **FR-003**: Migração do banco sem perda de dados.
- **FR-004**: Peças visuais em `ui/components`, uma por arquivo.
