package br.app.contacerta.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Cores semânticas de valores (verde = entrada/positivo, vermelho = saída/negativo), com contraste AA. */
@Immutable
data class CoresFinanceiras(
    val entrada: Color,
    val saida: Color,
    val transferencia: Color,
)
