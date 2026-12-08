package br.app.contacerta.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Cores da marca que o Material não cobre: cartão de saldo, logo e faixas da regra 50/30/20. */
@Immutable
data class CoresMarca(
    val destaque: Color,
    val bordaDestaque: Color,
    val logoLetra: Color,
    val logoSinal: Color,
    val avisoFundo: Color,
    val avisoTexto: Color,
) {
    val sobreDestaque = Color.White
    val sobreDestaqueSuave = Color(0xFFB8C7DC)
    val desejos = Color(0xFFF5A524)
    val futuro = Color(0xFF12A150)
    val barraReceitas = Color(0xFF12A150)
    val barraDespesas = Color(0xFFE5484D)
}
