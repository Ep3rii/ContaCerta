# Spec 019: organização das telas

**Criada em**: 2026-12-12 · **Status**: concluída

**Input**: análise da organização das telas depois da v1.9.0. O mantenedor aceitou as três propostas: a aba
Lançamentos no lugar da aba 50/30/20, um período só para o app todo e "Desfazer" ao salvar um lançamento simples.

## Problemas

1. A lista de lançamentos, a tela mais usada depois do registro, só abria pelo "Ver todas" do Início, e nenhuma aba
   ficava marcada enquanto ela estava aberta.
2. A regra 50/30/20 aparecia em três lugares (Início, aba 50/30/20 e Relatórios) e ocupava uma aba inteira.
3. O Início tinha um mês próprio: em Dezembro no Início, o "Ver todas" abria a lista em "Todo o período".
4. Categorias e metas ficavam no ≡ misturadas com backup e "Sobre"; a sincronização aparecia no ≡ e na aba Contas.
5. Salvar não tinha desfazer: um lançamento salvo por engano precisava ser aberto e excluído.

## Mudanças

### O1 Barra inferior

Início · **Lançamentos** · **+** · Relatórios · Contas.

- A lista vira aba: sem seta de voltar, com o ≡ no topo, como as outras abas.
- O extrato de um banco (tocar numa conta) continua uma tela sobre a aba Contas, com seta de voltar e o nome do
  banco no título.
- O "Exportar lançamentos" do ≡ abre a aba Lançamentos com o menu de exportar aberto.

### O2 Regra 50/30/20 dentro de Relatórios

- A aba Relatórios ganha uma faixa logo abaixo do período: **Visão geral | Regra 50/30/20**. A Regra mostra tudo o
  que a antiga aba mostrava (rosca, faixas, guardar, ajustar metas, alertas e despesas por categoria).
- "Ver detalhes", no cartão da regra do Início, abre Relatórios já na Regra.
- A faixa abre em Visão geral: quem toca na aba Relatórios espera os relatórios. A Regra fica a um toque, e o
  Início leva direto a ela.

### O3 Um período para o app todo

- Início, Lançamentos, Relatórios (as duas vistas), Contas e o extrato usam o mesmo período. Mudar o período em
  qualquer tela muda em todas.
- O Início sempre mostra um mês: o do período, quando ele é um mês; senão, o mês atual. Mudar o mês no Início passa
  o período para esse mês.
- "Ver todas" e "Ver detalhes" no Início levam o mês que estava na tela: a lista e a regra abrem nesse mês.
- Ao abrir o app, o período volta para o mês atual. Antes, Relatórios lembrava o período entre uma abertura e outra
  e o Início não; agora os dois começam no mês de hoje.

### O4 Menu ≡

- Dois grupos: **Organizar** (Categorias, Metas da regra, Importar planilha, Exportar lançamentos) e **Conta e
  proteção** (Sincronização, Segurança e backup, Sobre).
- O cartão da sincronização sai da aba Contas; o Início continua mostrando "Nuvem ligada" / "Só no aparelho", que abre
  a sincronização.

### O5 Desfazer ao salvar

- Ao salvar um lançamento **novo** sem parcelas e sem repetição (entrada, saída ou transferência), o aviso
  "Lançamento salvo" ganha **Desfazer** por pelo menos 5 segundos.
- Desfazer exclui o que acabou de ser criado (os dois lados, numa transferência), do mesmo jeito que a exclusão
  comum.
- Edições, parcelas e repetições continuam sem desfazer: desfazer nesses casos exigiria guardar a versão anterior
  ou apagar uma série inteira.

## Requirements

- **FR-001**: Nenhuma função some: cada tela que saiu de um lugar continua a um ou dois toques.
- **FR-002**: Mudar o período em uma tela muda o período de todas as outras.
- **FR-003**: O Desfazer aparece só quando é seguro desfazer (lançamento novo, sem parcelas nem repetição).
- **FR-004**: Peças visuais em `ui/components`, uma por arquivo.
