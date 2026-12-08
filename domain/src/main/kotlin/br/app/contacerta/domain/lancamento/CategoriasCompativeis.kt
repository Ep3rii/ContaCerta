package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento

/** Categorias que podem aparecer no formulário para cada tipo de lançamento (FR-014a). */
object CategoriasCompativeis {
    /**
     * `true` se uma categoria do tipo [tipoCategoria] serve para um lançamento [tipo]: saída aceita DESPESA ou AMBOS,
     * entrada aceita RECEITA ou AMBOS, transferência só TRANSFERENCIA, e MISTO (importado) aceita qualquer uma.
     */
    fun compativel(
        tipo: TipoLancamento,
        tipoCategoria: TipoCategoria,
    ): Boolean =
        when (tipo) {
            TipoLancamento.SAIDA -> tipoCategoria == TipoCategoria.DESPESA || tipoCategoria == TipoCategoria.AMBOS
            TipoLancamento.ENTRADA -> tipoCategoria == TipoCategoria.RECEITA || tipoCategoria == TipoCategoria.AMBOS
            TipoLancamento.TRANSFERENCIA -> tipoCategoria == TipoCategoria.TRANSFERENCIA
            TipoLancamento.MISTO -> true
        }

    /** Categorias ativas e compatíveis com [tipo], na ordem recebida. */
    fun filtrar(
        tipo: TipoLancamento,
        categorias: List<Categoria>,
    ): List<Categoria> = categorias.filter { !it.arquivada && compativel(tipo, it.tipo) }
}
