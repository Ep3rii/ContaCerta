package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType

/** Campo de senha com o texto oculto (o campo seguro do Material, que também evita copiar a senha). */
@Composable
fun CampoSenha(
    valor: String,
    onValor: (String) -> Unit,
    rotulo: Int,
    tag: String,
) {
    OutlinedSecureTextField(
        state = rememberTextoSincronizado(valor, onValor),
        label = { Text(stringResource(rotulo)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}
