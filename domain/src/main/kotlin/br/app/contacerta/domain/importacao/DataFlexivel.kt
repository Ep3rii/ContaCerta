package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

/**
 * Datas de planilhas em português e inglês (spec 009): numéricas na [OrdemData] da aba, aaaa-mm-dd, com hora no fim,
 * com o nome do mês ("10/mar/2026", "10 de março de 2026", "Mar 10, 2026"), células de data e serial do Excel.
 */
object DataFlexivel {
    private val iso = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})(?:[t ].*)?$""")
    private val numerica = Regex("""^(\d{1,2})[/.-](\d{1,2})[/.-](\d{2}|\d{4})(?:\s+\d{1,2}:\d{2}.*)?$""")
    private val diaMesNome = Regex("""^(\d{1,2})(?:\s+de)?[\s/.-]+([a-z]+)\.?(?:\s+de)?[\s/.-]+(\d{2}|\d{4})$""")
    private val mesNomeDia = Regex("""^([a-z]+)\.?\s+(\d{1,2}),?\s+(\d{4})$""")
    private val serial = Regex("""\d{1,6}(\.\d+)?""")
    private const val PIVO_SECULO = 70
    private const val SECULO_20 = 1900
    private const val SECULO_21 = 2000

    private val meses: Map<String, Int> =
        listOf(
            listOf("jan", "janeiro", "january"),
            listOf("fev", "fevereiro", "feb", "february"),
            listOf("mar", "marco", "march"),
            listOf("abr", "abril", "apr", "april"),
            listOf("mai", "maio", "may"),
            listOf("jun", "junho", "june"),
            listOf("jul", "julho", "july"),
            listOf("ago", "agosto", "aug", "august"),
            listOf("set", "setembro", "sep", "sept", "september"),
            listOf("out", "outubro", "oct", "october"),
            listOf("nov", "novembro", "november"),
            listOf("dez", "dezembro", "dec", "december"),
        ).flatMapIndexed { i, nomes -> nomes.map { it to i + 1 } }.toMap()

    /** Data da [celula], ou `null` se ausente ou inválida. */
    fun deCelula(
        celula: Celula,
        ordem: OrdemData,
    ): LocalDate? =
        when (celula) {
            Celula.Vazia -> null
            is Celula.Data -> celula.valor
            is Celula.Numero -> DataBr.deSerialExcel(celula.valor)
            is Celula.Texto -> {
                val t = celula.valor.trim()
                interpretar(t, ordem) ?: t.takeIf { serial.matches(it) }?.let { DataBr.deSerialExcel(it.toDouble()) }
            }
        }

    /** Data do [texto], ou `null` se não for uma data válida. */
    fun interpretar(
        texto: String,
        ordem: OrdemData,
    ): LocalDate? {
        val s = TextoNormalizado.normalizar(texto).trim()
        return iso.matchEntire(s)?.destructured?.let { (a, m, d) -> criar(a.toInt(), m.toInt(), d.toInt()) }
            ?: numerica.matchEntire(s)?.destructured?.let { (x, y, a) ->
                val (d, m) = if (ordem == OrdemData.DIA_MES) x to y else y to x
                criar(ano(a), m.toInt(), d.toInt())
            }
            ?: diaMesNome.matchEntire(s)?.destructured?.let { (d, nome, a) -> meses[nome]?.let { criar(ano(a), it, d.toInt()) } }
            ?: mesNomeDia.matchEntire(s)?.destructured?.let { (nome, d, a) -> meses[nome]?.let { criar(a.toInt(), it, d.toInt()) } }
    }

    private fun ano(digitos: String): Int {
        val a = digitos.toInt()
        return when {
            digitos.length > 2 -> a
            a < PIVO_SECULO -> SECULO_21 + a
            else -> SECULO_20 + a
        }
    }

    private fun criar(
        ano: Int,
        mes: Int,
        dia: Int,
    ): LocalDate? = runCatching { LocalDate(ano, mes, dia) }.getOrNull()
}
