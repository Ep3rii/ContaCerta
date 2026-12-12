package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.TituloSecao

/** Tela "Mais", aberta pelo menu do Início: um cartão por assunto. */
@Composable
fun MaisScreen(
    acoes: AcoesMais,
    onVoltar: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(stringResource(R.string.nav_mais), onVoltar)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Dois grupos (spec 019, O4): o que se usa para organizar as finanças primeiro, a proteção e o app depois.
            Secao(
                R.string.mais_secao_organizar,
                ItemMais(
                    R.string.mais_categorias,
                    R.string.mais_categorias_desc,
                    Icons.Filled.Category,
                    TagsMais.CATEGORIAS,
                    acoes.onCategorias,
                ),
                ItemMais(R.string.mais_metas, R.string.mais_metas_desc, Icons.Filled.Percent, TagsMais.METAS, acoes.onMetas),
                ItemMais(R.string.mais_importar, R.string.mais_importar_desc, Icons.Filled.UploadFile, TagsMais.IMPORTAR, acoes.onImportar),
                ItemMais(R.string.mais_exportar, R.string.mais_exportar_desc, Icons.Filled.Download, TagsMais.EXPORTAR, acoes.onExportar),
            )
            Secao(
                R.string.mais_secao_conta,
                ItemMais(R.string.mais_conta, R.string.mais_conta_desc, Icons.Filled.Cloud, TagsMais.CONTA, acoes.onConta),
                ItemMais(
                    R.string.mais_seguranca,
                    R.string.mais_seguranca_desc,
                    Icons.Filled.Security,
                    TagsMais.SEGURANCA,
                    acoes.onSeguranca,
                ),
                ItemMais(R.string.mais_sobre, R.string.mais_sobre_desc, Icons.Filled.Info, TagsMais.SOBRE, acoes.onSobre),
            )
        }
    }
}

@Composable
private fun Secao(
    titulo: Int,
    vararg itens: ItemMais,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSecao(stringResource(titulo))
        Cartao(Modifier.fillMaxWidth()) {
            itens.forEachIndexed { i, item ->
                if (i > 0) DivisorCartao()
                LinhaNavegacao(
                    stringResource(item.titulo),
                    item.onClick,
                    Modifier.testTag(item.tag),
                    detalhe = stringResource(item.descricao),
                    icone = item.icone,
                )
            }
        }
    }
}
