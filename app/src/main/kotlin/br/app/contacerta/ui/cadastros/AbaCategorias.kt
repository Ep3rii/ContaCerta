package br.app.contacerta.ui.cadastros

import androidx.annotation.StringRes
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoCategoria

/**
 * Abas da tela Categorias: saídas e entradas (spec 006). Uma categoria antiga de "Entrada e saída" aparece nas duas. As de
 * transferência não aparecem: a transferência não pede categoria.
 */
enum class AbaCategorias(
    @StringRes val rotulo: Int,
    val tipoNovo: TipoCategoria,
) {
    DESPESAS(R.string.categorias_aba_despesas, TipoCategoria.DESPESA),
    RECEITAS(R.string.categorias_aba_receitas, TipoCategoria.RECEITA),
    ;

    /** `true` se uma categoria do [tipo] aparece nesta aba. */
    fun mostra(tipo: TipoCategoria): Boolean = tipo == tipoNovo || tipo == TipoCategoria.AMBOS
}
