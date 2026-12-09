package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Money

/** Valor em reais para usar dentro de uma frase; oculto quando "Ocultar valores" está ligado. */
@Composable
fun valorTexto(valor: Money): String = if (LocalOcultarValores.current) OCULTO else MoedaBr.formatar(valor)

private const val OCULTO = "R$ ••••"
