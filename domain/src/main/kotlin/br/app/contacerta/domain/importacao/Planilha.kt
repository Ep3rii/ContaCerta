package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.format.DataBr
import kotlin.math.abs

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
