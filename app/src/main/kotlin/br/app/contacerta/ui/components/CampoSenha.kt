package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

/** Campo de senha com o texto oculto. */
@Composable
fun CampoSenha(
    valor: String,
    onValor: (String) -> Unit,
    rotulo: Int,
    tag: String,
) {
    CampoTexto(
        valor,
        onValor,
        stringResource(rotulo),
        Modifier.testTag(tag),
        teclado = KeyboardType.Password,
        transformacao = PasswordVisualTransformation(),
    )
}
