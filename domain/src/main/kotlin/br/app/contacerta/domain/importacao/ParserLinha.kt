package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.datetime.LocalDate

/**
 * Regra I2: interpreta uma linha da aba com o [mapeamento] da regra I1.
 * - Datas: as de [DataFlexivel], na [ordem] de dia e mês da aba.
 * - Valores: os de [ValorFlexivel]; nas colunas de entrada e saída, negativos viram absolutos; vazio = 0.
 * - Coluna de valor única (spec 009): o tipo (D/C, Débito, Debit…), um sufixo D/C ou o sinal dizem se é saída; um
 *   valor positivo é [positivo] (entrada, salvo o ajuste da pessoa — spec 010).
 * - Padrões: conta = nome da aba, categoria = "Não Classificado", grupo = "A classificar",
 *   descrição vazia = "(sem descrição)" (como no protótipo).
 */
class ParserLinha(
    private val mapeamento: MapeamentoColunas,
    private val nomeAba: String,
    private val ordem: OrdemData = OrdemData.DIA_MES,
    private val positivo: SentidoDoValor = SentidoDoValor.ENTRADA,
) {
    private val valorUnico =
        CampoPlanilha.VALOR in mapeamento.campos && CampoPlanilha.ENTRADA !in mapeamento.campos && CampoPlanilha.SAIDA !in mapeamento.campos

    /** Interpreta as [celulas] de uma linha de dados (sem o cabeçalho). */
    fun interpretar(celulas: List<Celula>): ResultadoLinha {
        val data = DataFlexivel.deCelula(celula(celulas, CampoPlanilha.DATA), ordem)
        val valores = valores(celulas)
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

    /**
     * A linha como [LinhaComProblema] (spec 011), se ela ficou de fora por data ou valor e tem algum valor escrito;
     * senão, `null`.
     */
    fun problema(
        celulas: List<Celula>,
        aba: String,
        numero: Int,
    ): LinhaComProblema? {
        val motivo =
            when (interpretar(celulas)) {
                ResultadoLinha.SemData -> MotivoProblema.DATA
                ResultadoLinha.Invalida -> MotivoProblema.VALOR
                else -> return null
            }
        val textoValor =
            (CAMPOS_VALOR + CampoPlanilha.VALOR).map { celula(celulas, it).comoTexto() }.filter { it.isNotBlank() }.joinToString(" · ")
        val rascunho =
            linha(
                celulas,
                DataFlexivel.deCelula(celula(celulas, CampoPlanilha.DATA), ordem) ?: SEM_DATA,
                List(CAMPOS_VALOR.size) {
                    Money.ZERO
                },
            )
        // Sem nenhum valor (ex.: "Saldo anterior" sem data), não há o que corrigir.
        if (textoValor.isBlank()) return null
        return LinhaComProblema(aba, numero, motivo, celula(celulas, CampoPlanilha.DATA).comoTexto(), textoValor, rascunho)
    }

    /** Entrada, saída, transferência recebida e enviada; `null` no lugar de um valor ilegível. */
    private fun valores(celulas: List<Celula>): List<Money?> {
        val comuns = CAMPOS_VALOR.map { valorAbsoluto(celula(celulas, it), mapeamento.ingles) }
        if (!valorUnico) return comuns
        val unico = valorComSinal(celula(celulas, CampoPlanilha.VALOR), mapeamento.ingles) ?: return listOf(null) + comuns.drop(1)
        val sentido =
            SentidoDoValor.de(texto(celulas, CampoPlanilha.TIPO))
                ?: if (unico.isNegative) positivo.oposto else positivo
        val (entrada, saida) = if (sentido == SentidoDoValor.SAIDA) Money.ZERO to unico.abs() else unico.abs() to Money.ZERO
        return listOf(entrada, saida) + comuns.drop(2)
    }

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

        /** Data do rascunho de uma linha sem data: trocada pela data que a pessoa informar. */
        private val SEM_DATA = LocalDate(1970, 1, 1)

        /** Data da célula no padrão brasileiro, ou `null` se ausente ou inválida. */
        fun data(celula: Celula): LocalDate? = DataFlexivel.deCelula(celula, OrdemData.DIA_MES)

        /** Valor absoluto da célula no padrão brasileiro; vazio = zero; `null` se o texto não for um valor. */
        fun valor(celula: Celula): Money? = valorAbsoluto(celula, ingles = false)

        private fun valorAbsoluto(
            celula: Celula,
            ingles: Boolean,
        ): Money? = valorComSinal(celula, ingles)?.abs()

        private fun valorComSinal(
            celula: Celula,
            ingles: Boolean,
        ): Money? =
            when (celula) {
                Celula.Vazia -> Money.ZERO
                is Celula.Numero -> MoedaBr.deNumeroExcel(celula.valor)
                is Celula.Texto -> if (celula.valor.isBlank()) Money.ZERO else ValorFlexivel.interpretar(celula.valor, ingles)
                is Celula.Data -> null
            }
    }
}
