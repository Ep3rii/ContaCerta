package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money

/** Estado da tela de lançamentos (US1 + US3). Os itens chegam paginados em [LancamentosViewModel.linhas]. */
data class ListaUiState(
    val carregando: Boolean = true,
    val semContas: Boolean = false,
    val confirmandoExclusao: ItemLancamento? = null,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val filtro: FiltroLancamentos = FiltroLancamentos.VAZIO,
    val ordenacao: Ordenacao = Ordenacao.PADRAO,
    val totais: TotaisFiltro = TotaisFiltro(0, Money.ZERO, Money.ZERO),
    val contas: List<Conta> = emptyList(),
    /** Saldo de hoje por conta, o mesmo da aba Contas; não depende do período. */
    val saldos: Map<Id, Money> = emptyMap(),
    val categorias: List<Categoria> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    /** Falha ao ler o banco; a tela oferece "Tentar novamente". */
    val erro: Boolean = false,
) {
    /** Existe algum lançamento em algum período (para escolher a mensagem de lista vazia). */
    val temLancamentos: Boolean get() = anos.isNotEmpty()
}
