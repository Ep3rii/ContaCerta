package br.app.contacerta.domain.exportacao

import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Uma linha do arquivo exportado (contracts/file-formats.md › Exportação), com os nomes atuais dos cadastros. */
data class LinhaExportacao(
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
    /** Forma de transação e parcela ("2/10"); vazias nos lançamentos antigos (spec 006). */
    val forma: String = "",
    val parcela: String = "",
) {
    /** Valores na ordem das colunas de valor do [CABECALHO]. */
    val valores: List<Money> get() = listOf(entrada, saida, transfEntrada, transfSaida)

    /** Campos como texto para o CSV: data `dd/mm/aaaa`, valores `1234,56` e zero como célula vazia (FR-024). */
    fun comoTexto(): List<String> =
        listOf(DataBr.formatar(data), conta, descricao, categoria, subcategoria) +
            valores.map { valorCsv(it) } +
            listOf(contaVinculada, grupo, forma, parcela)

    companion object {
        /** Cabeçalho exato do CSV e do XLSX (US4-7). */
        val CABECALHO =
            listOf(
                "Data",
                "Conta",
                "Descrição",
                "Categoria",
                "Subcategoria",
                "Entrada",
                "Saída",
                "Transf Entrada",
                "Transf Saída",
                "Conta Vinculada",
                "Grupo 50/30/20",
                "Forma de transação",
                "Parcela",
            )

        /** Valor para CSV: vírgula decimal, sem símbolo nem separador de milhar; zero vira vazio. */
        fun valorCsv(valor: Money): String = if (valor == Money.ZERO) "" else MoedaBr.formatarSemSimbolo(valor)
    }
}
