package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.TipoCategoria

/** Tipos que a pessoa pode escolher para uma categoria (spec 006, US4). */
object TiposDeCategoria {
    /**
     * Uma categoria nova é de saída ou de entrada. Uma antiga de outro tipo (entrada e saída, ou transferência) mantém o
     * tipo que tem até a pessoa trocar, para nada mudar sem ela pedir.
     */
    fun opcoes(atual: TipoCategoria): List<TipoCategoria> =
        listOf(TipoCategoria.DESPESA, TipoCategoria.RECEITA) +
            listOf(atual).filter { it != TipoCategoria.DESPESA && it != TipoCategoria.RECEITA }
}
