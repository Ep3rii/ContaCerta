package br.app.contacerta.domain.regra

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id

/**
 * Grupos que o app grava sem mostrar (spec 005): as telas pedem só a faixa da regra, mas o lançamento, as planilhas, os
 * backups e a sincronização continuam usando o grupo.
 */
enum class GrupoInterno(
    val nome: String,
    val faixa: FaixaRegra,
) {
    NECESSIDADES("Necessidades", FaixaRegra.NECESSIDADES),
    DESEJOS("Desejos", FaixaRegra.DESEJOS),
    FUTURO("Futuro financeiro", FaixaRegra.FUTURO),
    FORA_DA_REGRA("Fora da regra", FaixaRegra.NENHUMA),
    RECEITA("Receita", FaixaRegra.NENHUMA),
    TRANSFERENCIA("Transferência", FaixaRegra.NENHUMA),
    ;

    /** A pessoa podia mudar a faixa de um grupo: o segundo nome serve quando o primeiro está em outra faixa. */
    private val nomes: List<String> get() = listOf(nome, "$nome (regra)")

    /** O grupo com este nome ou, se não houver, qualquer um da mesma faixa. */
    fun em(grupos: List<Grupo>): Grupo? = peloNome(grupos) ?: grupos.firstOrNull { it.faixa == faixa }

    private fun peloNome(grupos: List<Grupo>): Grupo? {
        val aceitos = nomes.map(TextoNormalizado::normalizar)
        return grupos.firstOrNull { it.faixa == faixa && it.nomeNorm in aceitos }
    }

    /** Fora da regra, o nome separa receita, transferência e despesa; nas outras faixas, basta um grupo. */
    private fun falta(grupos: List<Grupo>): Boolean = if (faixa == FaixaRegra.NENHUMA) peloNome(grupos) == null else em(grupos) == null

    companion object {
        /** Grupo gravado numa despesa da [faixa]. */
        fun daFaixa(faixa: FaixaRegra): GrupoInterno =
            when (faixa) {
                FaixaRegra.NECESSIDADES -> NECESSIDADES
                FaixaRegra.DESEJOS -> DESEJOS
                FaixaRegra.FUTURO -> FUTURO
                FaixaRegra.NENHUMA -> FORA_DA_REGRA
            }

        /** Id do grupo para a [faixa], mantendo o [atual] se ele já for dela (pode ser um grupo próprio antigo). */
        fun escolher(
            faixa: FaixaRegra,
            atual: Id?,
            grupos: List<Grupo>,
        ): Id? = atual?.takeIf { id -> grupos.any { it.id == id && it.faixa == faixa } } ?: daFaixa(faixa).em(grupos)?.id

        /** Os grupos internos que ainda não existem em [grupos], prontos para gravar. */
        fun faltantes(
            grupos: List<Grupo>,
            novoId: () -> Id,
        ): List<Grupo> {
            val usados = grupos.map { it.nomeNorm }
            return entries.filter { it.falta(grupos) }.mapIndexedNotNull { i, g ->
                val nome = g.nomes.firstOrNull { TextoNormalizado.normalizar(it) !in usados }
                nome?.let { Grupo(novoId(), it, g.faixa, ordem = grupos.size + i) }
            }
        }
    }
}
