package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.EstadoDestaque

/** Fim da importação, com a opção de trazer outro arquivo. */
@Composable
internal fun ImportacaoConcluida(
    importados: Int,
    acoes: AcoesImportar,
) {
    EstadoDestaque(
        Icons.Filled.CheckCircle,
        pluralStringResource(R.plurals.importar_concluida, importados, importados),
        Modifier.padding(top = 48.dp).testTag(TagsImportar.CONCLUIDA),
    ) { BotaoContorno(stringResource(R.string.importar_outra), acoes.recomecar) }
}

/** O que deu errado e como tentar de novo. */
@Composable
internal fun ErroDaImportacao(
    tipo: ErroImportacao,
    acoes: AcoesImportar,
) {
    val titulo =
        when (tipo) {
            ErroImportacao.FORMATO -> R.string.importar_erro_formato_titulo
            ErroImportacao.SEM_ABAS -> R.string.importar_erro_sem_abas_titulo
            ErroImportacao.GRAVACAO -> R.string.importar_titulo
        }
    val texto = if (tipo == ErroImportacao.GRAVACAO) R.string.importar_erro_gravacao else R.string.importar_erro_formato_texto
    EstadoDestaque(Icons.Filled.ErrorOutline, stringResource(titulo), Modifier.padding(top = 32.dp), stringResource(texto), erro = true) {
        BotaoPrincipal(stringResource(R.string.importar_escolher), acoes.escolherArquivo, Modifier.testTag(TagsImportar.ESCOLHER))
    }
}
