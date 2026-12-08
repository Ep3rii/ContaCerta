package br.app.contacerta.ui.cadastros

import androidx.annotation.StringRes
import br.app.contacerta.R
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra

/** Parte da lista de categorias: as de uma [faixa] da regra, as sem regra definida ou as arquivadas. */
data class SecaoCategorias(
    @StringRes val titulo: Int?,
    val faixa: FaixaRegra?,
    val categorias: List<Categoria>,
) {
    companion object {
        /** Seções da [aba], sem as vazias: só as despesas são separadas pela regra, e as arquivadas vão para o fim. */
        fun de(
            estado: CadastrosUiState,
            aba: AbaCategorias,
        ): List<SecaoCategorias> {
            val (arquivadas, ativas) = estado.categorias.filter { aba.mostra(it.tipo) }.partition { it.arquivada }
            val secoes = if (aba == AbaCategorias.DESPESAS) porFaixa(estado, ativas) else listOf(SecaoCategorias(null, null, ativas))
            return (secoes + SecaoCategorias(R.string.categorias_arquivadas, null, arquivadas)).filter { it.categorias.isNotEmpty() }
        }

        private fun porFaixa(
            estado: CadastrosUiState,
            ativas: List<Categoria>,
        ): List<SecaoCategorias> {
            val porFaixa = ativas.groupBy { estado.faixa(it.grupoPadraoId) }
            return (FaixaRegra.entries + null).map { faixa ->
                SecaoCategorias(faixa?.rotulo() ?: R.string.categoria_regra_escolher, faixa, porFaixa[faixa].orEmpty())
            }
        }
    }
}
