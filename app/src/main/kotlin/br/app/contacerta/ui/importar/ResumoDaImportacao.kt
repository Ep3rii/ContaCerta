package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.ResumoImportacao
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.components.Cartao

@Composable
internal fun ResumoDaImportacao(
    etapa: EtapaImportacao.Resumo,
    acoes: AcoesImportar,
) {
    val plano = etapa.plano
    val r = plano.resumo
    TituloDaImportacao(stringResource(R.string.importar_resumo_titulo, plano.nomeArquivo))
    Text(
        stringResource(
            if (plano.modo ==
                ModoImportacao.SUBSTITUIR
            ) {
                R.string.importar_modo_substituir_info
            } else {
                R.string.importar_modo_acrescentar_info
            },
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    Cartao(Modifier.fillMaxWidth().testTag(TagsImportar.RESUMO)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            NumeroDaImportacao(R.string.importar_a_importar, r.importados, destaque = true)
            if (plano.modo == ModoImportacao.ACRESCENTAR) NumeroDaImportacao(R.string.importar_duplicados, r.duplicados)
            NumeroDaImportacao(R.string.importar_sem_data, r.semData)
            NumeroDaImportacao(R.string.importar_sem_valor, r.semValor)
            if (r.invalidas > 0) NumeroDaImportacao(R.string.importar_invalidas, r.invalidas)
        }
    }
    ListasDaImportacao(r)
    if (r.importados == 0) Text(stringResource(R.string.importar_nada), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = acoes.cancelar, modifier = Modifier.weight(1f).testTag(TagsImportar.CANCELAR)) {
            Text(stringResource(R.string.cancelar))
        }
        Button(onClick = acoes.importar, enabled = r.importados > 0, modifier = Modifier.weight(1f).testTag(TagsImportar.CONFIRMAR)) {
            Text(stringResource(R.string.importar_confirmar))
        }
    }
    if (etapa.confirmandoSubstituir) {
        AlertDialog(
            onDismissRequest = acoes.voltarDaConfirmacao,
            title = { Text(stringResource(R.string.importar_substituir_confirmacao_titulo)) },
            text = { Text(pluralStringResource(R.plurals.importar_substituir_confirmacao_texto, r.importados, r.importados)) },
            confirmButton = {
                TextButton(
                    onClick = acoes.importar,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.importar_substituir)) }
            },
            dismissButton = { TextButton(onClick = acoes.voltarDaConfirmacao) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

@Composable
private fun NumeroDaImportacao(
    rotulo: Int,
    valor: Int,
    destaque: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val estilo = if (destaque) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        Text(stringResource(rotulo), style = estilo, modifier = Modifier.weight(1f))
        Text(valor.toString(), style = estilo)
    }
}

@Composable
private fun ListasDaImportacao(r: ResumoImportacao) {
    val itens =
        listOfNotNull(
            r.abasLidas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_lidas, it.joinToString(", ")) },
            r.abasIgnoradas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_ignoradas, it.joinToString(", ")) },
            r.contasCriadas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_contas_criadas, it.joinToString(", ")) },
            r.categoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_categorias_criadas, it.joinToString(", ")) },
            r.subcategoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_subcategorias_criadas, it.joinToString(", ")) },
            r.gruposCriados.filterNot(ListaSugerida::conheceGrupo).takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_grupos_fora, it.joinToString(", ")) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itens.forEachIndexed { i, texto ->
            if (i > 0) HorizontalDivider()
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
