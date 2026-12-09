package br.app.contacerta.domain.regra

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.TipoCategoria

/**
 * A transferência não pede categoria (spec 006, US5), mas continua gravando uma, como na planilha: "TRANSF SAIDA" no lado
 * que sai e "TRANSF ENTRADA" no que entra. Quem começou com o app vazio não tem essas categorias.
 */
object CategoriasDeTransferencia {
    val NOMES = listOf("TRANSF SAIDA", "TRANSF ENTRADA")

    /** Categorias que faltam, ou que estão arquivadas e voltam a valer. */
    fun faltantes(
        categorias: List<Categoria>,
        grupos: List<Grupo>,
        novoId: () -> Id,
    ): List<Categoria> {
        val grupo = GrupoInterno.TRANSFERENCIA.em(grupos)?.id
        return NOMES.mapNotNull { nome ->
            val existente = categorias.firstOrNull { it.nomeNorm == TextoNormalizado.normalizar(nome) }
            when {
                existente == null -> Categoria(novoId(), nome, TipoCategoria.TRANSFERENCIA, grupo)
                existente.arquivada && existente.tipo == TipoCategoria.TRANSFERENCIA -> existente.copy(arquivada = false)
                else -> null
            }
        }
    }
}
