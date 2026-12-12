# Spec 016: escolher os bancos na primeira abertura

**Criada em**: 2026-12-11 · **Status**: concluída

**Input**: "Faça a escolha dos bancos na primeira abertura." Achado da auditoria crítica (spec 015): a lista sugerida
criava os 10 bancos com saldo zero, e quem usa dois via oito contas paradas em Contas, no formulário e nos filtros.

## Como fica

1. Na primeira abertura, **Usar lista sugerida** abre a etapa **Quais bancos você usa?**, com os 10 bancos (cor do
   banco, nome e caixa de marcar). Nenhum vem marcado.
2. **Marcar todos** marca os 10 (e vira **Desmarcar todos**). O botão principal diz quantos: **Continuar com 2
   bancos**; sem nenhum, **Continuar sem bancos**.
3. Ao continuar, entram só as contas marcadas e as 10 categorias. **Voltar** (ou o voltar do Android) retorna à
   escolha inicial sem gravar nada.

## Requirements

- **FR-001**: Só os bancos marcados MUST virar contas, na ordem da lista; as categorias entram sempre.
- **FR-002**: Nada MUST ser gravado antes de "Continuar".
- **FR-003**: A peça do banco fica em `ui/components` (`OpcaoBanco`).

## Testes

- Domínio: `ListaSugerida.gerar(bancos)` só com os escolhidos.
- Dados: `carregarListaSugerida(bancos)` grava só essas contas e todas as categorias.
- ViewModel: escolher, desmarcar, marcar todos, voltar e confirmar.
- Screenshots da etapa nos dois temas; testes instrumentados passam pela etapa com "Marcar todos".
