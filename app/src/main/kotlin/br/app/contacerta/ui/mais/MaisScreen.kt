package br.app.contacerta.ui.mais

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/** Identificadores da aba Mais para testes de UI. */
object TagsMais {
    const val IMPORTAR = "mais_importar"
    const val CATEGORIAS = "mais_categorias"
    const val GRUPOS = "mais_grupos"
    const val METAS = "mais_metas"
    const val CONTA = "mais_conta"
    const val SEGURANCA = "mais_seguranca"
}

/** Aba "Mais": cadastros e funções de apoio (cadastros, conta, importação, segurança e backup). */
@Composable
fun MaisScreen(
    onImportar: () -> Unit,
    onCategorias: () -> Unit = {},
    onGrupos: () -> Unit = {},
    onMetas: () -> Unit = {},
    onConta: () -> Unit = {},
    onSeguranca: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        Item(R.string.mais_conta, R.string.mais_conta_desc, Icons.Filled.Cloud, TagsMais.CONTA, onConta)
        Item(R.string.mais_categorias, R.string.mais_categorias_desc, Icons.Filled.Category, TagsMais.CATEGORIAS, onCategorias)
        Item(R.string.mais_grupos, R.string.mais_grupos_desc, Icons.Filled.DonutLarge, TagsMais.GRUPOS, onGrupos)
        Item(R.string.mais_metas, R.string.mais_metas_desc, Icons.Filled.Percent, TagsMais.METAS, onMetas)
        Item(R.string.mais_importar, R.string.mais_importar_desc, Icons.Filled.UploadFile, TagsMais.IMPORTAR, onImportar)
        Item(R.string.mais_seguranca, R.string.mais_seguranca_desc, Icons.Filled.Security, TagsMais.SEGURANCA, onSeguranca)
    }
}

@Composable
private fun Item(
    titulo: Int,
    descricao: Int,
    icone: ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(titulo)) },
        supportingContent = { Text(stringResource(descricao)) },
        leadingContent = { Icon(icone, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick).testTag(tag),
    )
    HorizontalDivider()
}
