package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.datetime.LocalDate

/** Uma linha da planilha já interpretada, ainda com nomes de cadastros (os ids são resolvidos no plano). */
data class LinhaImportada(
    val data: LocalDate,
    val conta: String,
    val descricao: String,
    val categoria: String,
    val subcategoria: String,
    val entrada: Money,
    val saida: Money,
    val transfEntrada: Money,
    val transfSaida: Money,
    val contaVinculada: String,
    val grupo: String,
)

/** Resultado da leitura de uma linha (regra I2). */
sealed interface ResultadoLinha {
    /** Linha aproveitada. */
    data class Valida(
        val linha: LinhaImportada,
    ) : ResultadoLinha

    /** Linha totalmente vazia: pulada sem contar no resumo (como no protótipo). */
    data object Vazia : ResultadoLinha

    /** Data ausente ou inválida (ex.: 31/02/2026). */
    data object SemData : ResultadoLinha

    /** Nenhum dos quatro valores preenchido (ou todos zero). */
    data object SemValor : ResultadoLinha

    /** Valor ilegível ou acima de R$ 999.999.999,99. */
    data object Invalida : ResultadoLinha
}

/**
 * Regra I2: interpreta uma linha da aba com o [mapeamento] da regra I1.
 * - Datas: `dd/mm/aaaa`, `dd-mm-aa`, `aaaa-mm-dd`, serial do Excel ou célula de data.
 * - Valores: `R$ 1.234,56`, `1234,56`, `1234.56`, `(487,30)`, números da célula; negativos viram absolutos;
 *   vazio = 0.
 * - Padrões: conta = nome da aba, categoria = "Não Classificado", grupo = "A classificar",
 *   descrição vazia = "(sem descrição)" (como no protótipo).
 */
class ParserLinha(
    private val mapeamento: MapeamentoColunas,
    private val nomeAba: String,
) {
    /** Interpreta as [celulas] de uma linha de dados (sem o cabeçalho). */
    fun interpretar(celulas: List<Celula>): ResultadoLinha {
        val data = data(celula(celulas, CampoPlanilha.DATA))
        val valores = CAMPOS_VALOR.map { valor(celula(celulas, it)) }
        return when {
            celulas.all { it.estaVazia() } -> ResultadoLinha.Vazia
            data == null -> ResultadoLinha.SemData
            valores.any { it == null || it.cents > Money.MAX_LANCAMENTO_CENTS } -> ResultadoLinha.Invalida
            valores.none { it!!.isPositive } -> ResultadoLinha.SemValor
            else -> ResultadoLinha.Valida(linha(celulas, data, valores.map { it!! }))
        }
    }

    private fun linha(
        celulas: List<Celula>,
        data: LocalDate,
        valores: List<Money>,
    ) = LinhaImportada(
        data = data,
        conta = texto(celulas, CampoPlanilha.CONTA).ifEmpty { nomeAba.trim() }.take(Conta.NOME_MAX),
        descricao = texto(celulas, CampoPlanilha.DESCRICAO).ifEmpty { SEM_DESCRICAO }.take(Lancamento.DESCRICAO_MAX),
        categoria = texto(celulas, CampoPlanilha.CATEGORIA).ifEmpty { CATEGORIA_PADRAO }.take(Categoria.NOME_MAX),
        subcategoria = texto(celulas, CampoPlanilha.SUBCATEGORIA).take(Subcategoria.NOME_MAX),
        entrada = valores[0],
        saida = valores[1],
        transfEntrada = valores[2],
        transfSaida = valores[INDICE_TRANSF_SAIDA],
        contaVinculada = texto(celulas, CampoPlanilha.CONTA_VINCULADA).take(Conta.NOME_MAX),
        grupo = texto(celulas, CampoPlanilha.GRUPO).ifEmpty { GRUPO_PADRAO }.take(Grupo.NOME_MAX),
    )

    private fun celula(
        celulas: List<Celula>,
        campo: CampoPlanilha,
    ): Celula = mapeamento.indice(campo)?.let { celulas.getOrNull(it) } ?: Celula.Vazia

    private fun texto(
        celulas: List<Celula>,
        campo: CampoPlanilha,
    ): String = celula(celulas, campo).comoTexto().replace(espacos, " ")

    companion object {
        /** Categoria das linhas sem categoria (contracts/file-formats.md). */
        const val CATEGORIA_PADRAO = "Não Classificado"

        /** Grupo das linhas sem grupo. */
        const val GRUPO_PADRAO = "A classificar"

        /** Descrição das linhas sem descrição. */
        const val SEM_DESCRICAO = "(sem descrição)"

        private val espacos = Regex("""\s+""")
        private val CAMPOS_VALOR =
            listOf(CampoPlanilha.ENTRADA, CampoPlanilha.SAIDA, CampoPlanilha.TRANSF_ENTRADA, CampoPlanilha.TRANSF_SAIDA)
        private const val INDICE_TRANSF_SAIDA = 3
        private val serial = Regex("""\d{1,6}(\.\d+)?""")

        /** Data da célula, ou `null` se ausente ou inválida. */
        fun data(celula: Celula): LocalDate? =
            when (celula) {
                Celula.Vazia -> null
                is Celula.Data -> celula.valor
                is Celula.Numero -> DataBr.deSerialExcel(celula.valor)
                is Celula.Texto -> {
                    val t = celula.valor.trim()
                    DataBr.interpretar(t) ?: t.takeIf { serial.matches(it) }?.let { DataBr.deSerialExcel(it.toDouble()) }
                }
            }

        /** Valor absoluto da célula; vazio = zero; `null` se o texto não for um valor. */
        fun valor(celula: Celula): Money? =
            when (celula) {
                Celula.Vazia -> Money.ZERO
                is Celula.Numero -> MoedaBr.deNumeroExcel(celula.valor)?.abs()
                is Celula.Texto -> if (celula.valor.isBlank()) Money.ZERO else MoedaBr.interpretar(celula.valor)?.abs()
                is Celula.Data -> null
            }
    }
}
