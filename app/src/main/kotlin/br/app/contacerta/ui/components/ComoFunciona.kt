package br.app.contacerta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/**
 * Resumo curto com o detalhe recolhido (spec 017, E8): "Como funciona" mostra a explicação completa só para quem quer,
 * em vez de parágrafos longos sempre abertos.
 */
@Composable
fun ComoFunciona(
    detalhe: String,
    modifier: Modifier = Modifier,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        BotaoTextoIcone(
            if (aberto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            stringResource(R.string.como_funciona),
            { aberto = !aberto },
        )
        AnimatedVisibility(aberto) { TextoApoio(detalhe) }
    }
}
