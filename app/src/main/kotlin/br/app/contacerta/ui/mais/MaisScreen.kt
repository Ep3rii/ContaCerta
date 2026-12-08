package br.app.contacerta.ui.mais

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.BarraTitulo

/** Identificadores da aba Mais para testes de UI. */
object TagsMais {
    const val IMPORTAR = "mais_importar"
    const val EXPORTAR = "mais_exportar"
    const val CATEGORIAS = "mais_categorias"
    const val GRUPOS = "mais_grupos"
    const val METAS = "mais_metas"
    const val CONTA = "mais_conta"
    const val SEGURANCA = "mais_seguranca"
    const val SOBRE = "mais_sobre"
}

/** Destinos da aba Mais. */
data class AcoesMais(
    val onImportar: () -> Unit = {},
    val onExportar: () -> Unit = {},
    val onCategorias: () -> Unit = {},
    val onGrupos: () -> Unit = {},
    val onMetas: () -> Unit = {},
    val onConta: () -> Unit = {},
    val onSeguranca: () -> Unit = {},
    val onSobre: () -> Unit = {},
)

/** Tela "Mais", aberta pelo menu do Início: conta e proteção, cadastros e metas, planilhas e Sobre. */
@Composable
fun MaisScreen(
    acoes: AcoesMais,
    onVoltar: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BarraTitulo(stringResource(R.string.nav_mais), onVoltar)
        Secao(R.string.mais_secao_conta)
        Item(R.string.mais_conta, R.string.mais_conta_desc, Icons.Filled.Cloud, TagsMais.CONTA, acoes.onConta)
        Item(R.string.mais_seguranca, R.string.mais_seguranca_desc, Icons.Filled.Security, TagsMais.SEGURANCA, acoes.onSeguranca)
        Secao(R.string.mais_secao_cadastros)
        Item(R.string.mais_categorias, R.string.mais_categorias_desc, Icons.Filled.Category, TagsMais.CATEGORIAS, acoes.onCategorias)
        Item(R.string.mais_grupos, R.string.mais_grupos_desc, Icons.Filled.DonutLarge, TagsMais.GRUPOS, acoes.onGrupos)
        Item(R.string.mais_metas, R.string.mais_metas_desc, Icons.Filled.Percent, TagsMais.METAS, acoes.onMetas)
        Secao(R.string.mais_secao_dados)
        Item(R.string.mais_importar, R.string.mais_importar_desc, Icons.Filled.UploadFile, TagsMais.IMPORTAR, acoes.onImportar)
        Item(R.string.mais_exportar, R.string.mais_exportar_desc, Icons.Filled.Download, TagsMais.EXPORTAR, acoes.onExportar)
        HorizontalDivider()
        Item(R.string.mais_sobre, R.string.mais_sobre_desc, Icons.Filled.Info, TagsMais.SOBRE, acoes.onSobre)
    }
}

@Composable
private fun Secao(titulo: Int) {
    Text(
        stringResource(titulo),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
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
}
