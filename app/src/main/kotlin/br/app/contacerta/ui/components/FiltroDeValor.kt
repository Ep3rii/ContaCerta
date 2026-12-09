package br.app.contacerta.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Mantém só o que pode fazer parte de um valor: algarismos, vírgula e ponto. */
internal fun filtrarValor(texto: String): String = texto.filter { it.isDigit() || it == ',' || it == '.' }.take(MAX_CARACTERES_VALOR)

/** "999.999.999.999,99" tem 18 caracteres; acima disso nenhum valor é aceito pela validação. */
internal const val MAX_CARACTERES_VALOR = 18
