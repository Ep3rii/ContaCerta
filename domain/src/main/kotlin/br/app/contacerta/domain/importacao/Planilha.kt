package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate
import kotlin.math.abs

/**
 * Conteúdo de uma célula lida de uma planilha (.xlsx, .xls ou .csv), já sem formatação de exibição.
 * Os leitores de `:data` produzem células; as regras de importação (I1, I2) as interpretam.
 */
sealed interface Celula {
    /** Célula sem conteúdo. */
    data object Vazia : Celula

    /** Texto como digitado (strings do Excel e todos os campos de CSV). */
    data class Texto(
        val valor: String,
    ) : Celula

    /** Número da célula, sem formatação. Também é como chegam datas sem estilo de data (serial do Excel). */
    data class Numero(
        val valor: Double,
    ) : Celula

    /** Célula com estilo de data, já convertida para data de calendário (sem fuso). */
    data class Data(
        val valor: LocalDate,
    ) : Celula
}

private const val LIMITE_INTEIRO = 1e15

/** Texto da célula para nomes e descrições: números inteiros saem sem ".0"; datas, em dd/mm/aaaa. */
fun Celula.comoTexto(): String =
    when (this) {
        Celula.Vazia -> ""
        is Celula.Texto -> valor.trim()
        is Celula.Numero -> if (valor % 1.0 == 0.0 && abs(valor) < LIMITE_INTEIRO) valor.toLong().toString() else valor.toString()
        is Celula.Data -> DataBr.formatar(valor)
    }

/** `true` se a célula não tem conteúdo útil (vazia ou só espaços). */
fun Celula.estaVazia(): Boolean = this == Celula.Vazia || (this is Celula.Texto && valor.isBlank())

/** Uma aba de planilha: nome e linhas, na ordem do arquivo. As linhas podem ser lidas sob demanda. */
class AbaPlanilha(
    val nome: String,
    val linhas: Sequence<List<Celula>>,
)
