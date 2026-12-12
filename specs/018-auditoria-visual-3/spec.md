# Spec 018: terceira auditoria visual

**Criada em**: 2026-12-12 · **Status**: concluída

**Input**: "Faça uma nova auditoria visual completa". Foram revistas as 85 telas de referência (claro, escuro, fonte
em 200%, tablet, telas pequenas) e usado o app no emulador: lançamento novo, lista, toque longo, exclusão e
exportação.

## Achados e correções (v1.9.0)

| # | Tela | Achado | Correção |
| --- | --- | --- | --- |
| A1 | Início | "Toque em + para registrar a primeira": lançamento é masculino | "registrar o primeiro" |
| A2 | Formulário | Ao abrir, o cursor do valor aparece antes do "0,00" | O cursor fica depois do "0,00", onde os dígitos entram |
| A3 | Início e Relatórios | Na regra, o percentual de Necessidades desce de linha (por causa do selo) e o de Desejos fica à direita: a mesma informação muda de lugar | O selo vira um ícone de alerta ao lado do percentual, que fica sempre à direita. O leitor de tela lê "acima da meta" |
| A4 | Início, fonte 200% | Os últimos lançamentos mostram só 4 ou 5 letras da descrição ("Super...") | Com a fonte ampliada, o valor desce para baixo da descrição, que pode usar 2 linhas |
| A5 | Formulário, fonte 200% | "Necessidades" quebra no meio da palavra ao lado de "Mudar" | Com a fonte ampliada, "Mudar" desce para baixo do nome da faixa |
| A6 | Barra inferior, fonte 200% | Cada rótulo encolhe por conta própria: "Início" grande e "Relatórios" pequeno | Os rótulos crescem até 1,3x e ficam do mesmo tamanho |
| A7 | Lista | Exportar é só um ícone escuro, sem nome, ao lado de "Filtros" em verde | Botão "Exportar" com ícone e texto, no estilo de "Filtros" |
| A8 | Lista | No menu do lançamento, "Excluir" tem a mesma cor de "Editar" | "Excluir" em vermelho, como as outras ações destrutivas |
| A9 | Contas, fonte 200% | O ícone dos botões fica pequeno ao lado do texto ampliado | O ícone cresce com a fonte, até 1,5x |

## O que foi visto e fica como está

- **Seletor de período com fonte em 200%**: os extremos ("Semana", "Personalizado") ficam cortados, mas a faixa rola e
  as bordas somem aos poucos (spec 015). Quebrar em duas linhas desmontaria o controle.
- **"Lançamento salvo" sem "Desfazer"**: desfazer um lançamento com parcelas ou repetições exige apagar a série toda.
  Fica para uma spec própria, se os testadores pedirem.
- **Erro "Um dia de 1 a 31" no cartão**: aparece só depois de tentar salvar sem o dia; a tela de referência mostra
  esse estado de propósito.

## Requirements

- **FR-001**: Peças visuais em `ui/components`, uma por arquivo.
- **FR-002**: Nenhuma informação some: o alerta da faixa continua visível (ícone e cor) e lido pelo leitor de tela.
- **FR-003**: Com a fonte do sistema em 200%, nenhum texto quebra no meio da palavra nas telas corrigidas.
