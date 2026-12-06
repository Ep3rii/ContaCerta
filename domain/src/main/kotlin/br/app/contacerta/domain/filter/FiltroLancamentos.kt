package br.app.contacerta.domain.filter

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Campo usado para ordenar a lista de lançamentos (FR-011). */
enum class CampoOrdenacao { DATA, ENTRADA, SAIDA }

/** Ordenação da lista; o padrão é data mais recente primeiro (US3-4). */
data class Ordenacao(
    val campo: CampoOrdenacao,
    val crescente: Boolean,
) {
    /** Escolher o mesmo campo inverte o sentido; escolher outro campo começa do maior para o menor. */
    fun alternar(novo: CampoOrdenacao): Ordenacao = if (novo == campo) copy(crescente = !crescente) else Ordenacao(novo, crescente = false)

    companion object {
        /** Data, mais recente primeiro. */
        val PADRAO = Ordenacao(CampoOrdenacao.DATA, crescente = false)
    }
}

/** Totais do rodapé da lista filtrada (FR-012): entradas, saídas e saldo sem transferências. */
data class TotaisFiltro(
    val quantidade: Int,
    val entradas: Money,
    val saidas: Money,
) {
    /** Entradas − saídas. */
    val saldo: Money get() = entradas - saidas
}

/**
 * Filtros da lista de lançamentos (regra F1, FR-010): texto da descrição (sem diferenciar maiúsculas e
 * acentos), conta, categoria, grupo, mês (1–12, de qualquer ano) e intervalo de datas, combinados com AND
 * entre si e com o período global. Campos nulos/vazios não filtram.
 */
data class FiltroLancamentos(
    val texto: String = "",
    val contaId: Id? = null,
    val categoriaId: Id? = null,
    val grupoId: Id? = null,
    val mes: Int? = null,
    val dataInicial: LocalDate? = null,
    val dataFinal: LocalDate? = null,
) {
    /** Texto normalizado usado na busca. */
    val termo: String get() = TextoNormalizado.normalizar(texto)

    /** Quantos critérios estão em uso (para o indicador do botão de filtros). */
    val criterios: Int
        get() =
            listOf(
                termo.isNotEmpty(),
                contaId != null,
                categoriaId != null,
                grupoId != null,
                mes != null,
                dataInicial != null,
                dataFinal != null,
            )
                .count { it }

    /** `true` se algum critério está em uso. */
    val ativo: Boolean get() = criterios > 0

    /** `true` se [l] atende a todos os critérios e ao [periodo] global. */
    fun aceita(
        l: Lancamento,
        periodo: Periodo,
    ): Boolean = periodo.contem(l.data) && aceitaTextoECadastros(l) && aceitaDatas(l.data)

    private fun aceitaTextoECadastros(l: Lancamento): Boolean =
        (termo.isEmpty() || l.descricaoNorm.contains(termo)) &&
            (contaId == null || l.contaId == contaId) &&
            (categoriaId == null || l.categoriaId == categoriaId) &&
            (grupoId == null || l.grupoId == grupoId)

    private fun aceitaDatas(data: LocalDate): Boolean =
        (mes == null || data.month.number == mes) &&
            (dataInicial == null || data >= dataInicial) &&
            (dataFinal == null || data <= dataFinal)

    companion object {
        /** Nenhum critério. */
        val VAZIO = FiltroLancamentos()

        /**
         * Lançamentos que atendem ao [filtro], na [ordenacao]. Uma transferência criada no app (par) aparece
         * uma vez: o lado de saída ou, com filtro de conta, o lado daquela conta. Empates mantêm a data mais
         * recente primeiro.
         */
        fun aplicar(
            lancamentos: List<Lancamento>,
            filtro: FiltroLancamentos,
            periodo: Periodo,
            ordenacao: Ordenacao,
        ): List<Lancamento> {
            val visiveis =
                lancamentos.filter { l ->
                    filtro.aceita(l, periodo) && (l.transferenciaId == null || filtro.contaId != null || l.transfSaida.isPositive)
                }
            val porCampo: Comparator<Lancamento> =
                when (ordenacao.campo) {
                    CampoOrdenacao.DATA -> compareBy { it.data }
                    CampoOrdenacao.ENTRADA -> compareBy { it.entrada }
                    CampoOrdenacao.SAIDA -> compareBy { it.saida }
                }
            val sentido = if (ordenacao.crescente) porCampo else porCampo.reversed()
            return visiveis.sortedWith(sentido.thenByDescending { it.data })
        }

        /** Rodapé (FR-012): quantidade de itens e totais sem transferências. */
        fun totais(visiveis: List<Lancamento>): TotaisFiltro {
            val comuns = visiveis.filter { !it.ehTransferencia }
            return TotaisFiltro(visiveis.size, Money.sum(comuns.map { it.entrada }), Money.sum(comuns.map { it.saida }))
        }
    }
}
