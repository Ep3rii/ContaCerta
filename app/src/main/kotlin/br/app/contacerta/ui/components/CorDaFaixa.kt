package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Cor da faixa da regra 50/30/20, a mesma em todas as telas. */
@Composable
fun FaixaRegra.cor(): Color =
    when (this) {
        FaixaRegra.NECESSIDADES -> MaterialTheme.colorScheme.secondary
        FaixaRegra.DESEJOS -> LocalCoresMarca.current.desejos
        FaixaRegra.FUTURO -> LocalCoresMarca.current.futuro
        FaixaRegra.NENHUMA -> MaterialTheme.colorScheme.outline
    }
