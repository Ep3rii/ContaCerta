# Spec 020: datas personalizadas e Início no mês de hoje

**Criada em**: 2026-12-12 · **Status**: concluída

**Input**: depois da v1.10.0, o mantenedor apontou três pontos:
- "Exportar lançamentos" no menu ≡ ficou sem sentido, porque a aba Lançamentos tem o próprio botão;
- o filtro de datas personalizado é confuso;
- o seletor de mês do Início parece estar no lugar errado.

Ele aceitou a proposta das datas e escolheu a opção A para o Início (sempre no mês atual).

## D1 Menu ≡ sem "Exportar lançamentos"

O item sai, junto com o pedido interno que abria o menu de exportar da lista sozinho. Exportar fica só na aba
Lançamentos.

## D2 Datas personalizadas

O que confundia:
- o diálogo abria com o mês inteiro marcado, e o primeiro toque apagava essa marcação sem aviso;
- não havia como saber se o próximo toque marcaria o início ou o fim;
- o dia de hoje tinha um círculo parecido com o de uma data escolhida;
- não havia atalhos.

O que mudou:
- **De** e **Até** no topo. O campo em destaque recebe o próximo toque, e o destaque passa para o Até depois do primeiro
  dia. Tocar num campo corrige só aquela data.
- Com o Até em destaque, cada toque corrige o fim; um dia antes do De vira o novo começo. Tocar no mesmo dia duas vezes
  escolhe um dia só.
- **Atalhos**: Últimos 7 dias, Últimos 30 dias, Mês passado, Últimos 3 meses e Este ano.
- O diálogo abre vazio, a não ser que o período já fosse personalizado.
- **Aplicar** mostra o período ("Aplicar 05/12 a 20/12") e só fica ativo com as duas datas.
- **Hoje** fica em negrito na cor da marca, sem círculo.

## D3 Início sempre no mês de hoje

- O seletor de mês sai do cartão do saldo. O cartão mostra o saldo de hoje e, abaixo, o nome do mês atual com as
  receitas e despesas dele.
- A regra 50/30/20 do Início é sempre a do mês atual.
- Outros meses ficam nas abas Lançamentos e Relatórios. **Ver todas** e **Ver detalhes** passam o período do app para o
  mês atual antes de abrir.
- Motivo: o seletor ficava entre o saldo de hoje, que não muda com o mês, e as receitas do mês escolhido. Isso misturava
  dois tempos no mesmo cartão.

## Requirements

- **FR-001**: Nenhuma função some: exportar continua na lista, e outros meses, nas abas de consulta.
- **FR-002**: Aplicar datas personalizadas exige as duas pontas.
- **FR-003**: Peças visuais em `ui/components`, uma por arquivo.
