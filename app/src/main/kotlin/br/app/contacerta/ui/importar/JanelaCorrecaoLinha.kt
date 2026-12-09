package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.LinhaComProblema
import br.app.contacerta.domain.importacao.LinhaCorrigida
import br.app.contacerta.domain.importacao.MotivoProblema
import br.app.contacerta.domain.lancamento.ValidacaoLancamento
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.CampoData
import br.app.contacerta.ui.components.CampoMoeda
import br.app.contacerta.ui.components.FaixaSegmentada
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TextoApoio

/** Janela para informar a data, o valor e o sentido de uma linha que ficou de fora (spec 011). */
@Composable
internal fun JanelaCorrecaoLinha(
    linha: LinhaComProblema,
    onCorrigir: (LinhaCorrigida) -> Unit,
    onFechar: () -> Unit,
) {
    val rascunho = linha.rascunho
    var data by rememberSaveable { mutableStateOf(if (linha.motivo == MotivoProblema.DATA) null else DataBr.formatar(rascunho.data)) }
    var valor by rememberSaveable { mutableStateOf("") }
    var saida by rememberSaveable { mutableStateOf(true) }
    val dataEscolhida = data?.let(DataBr::interpretar)
    val valorDigitado = ValidacaoLancamento.valor(valor)?.takeIf { it.isPositive }
    val pronta = dataEscolhida != null && valorDigitado != null
    Janela(
        stringResource(R.string.revisao_corrigir_titulo, linha.numero),
        onFechar,
        AcaoJanela(
            stringResource(R.string.revisao_usar),
            { if (dataEscolhida != null && valorDigitado != null) onCorrigir(LinhaCorrigida(dataEscolhida, valorDigitado, saida)) },
            tag = TagsImportar.REVISAO_USAR,
            ativo = pronta,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextoApoio(
                stringResource(
                    R.string.revisao_original,
                    rascunho.descricao,
                    linha.textoData.ifBlank {
                        "—"
                    },
                    linha.textoValor.ifBlank { "—" },
                ),
            )
            CampoData(dataEscolhida, { data = DataBr.formatar(it) }, stringResource(R.string.revisao_data), null, Modifier.fillMaxWidth())
            CampoMoeda(valor, { valor = it }, stringResource(R.string.revisao_valor), null, Modifier.fillMaxWidth())
            FaixaSegmentada(
                listOf(false to stringResource(R.string.mapa_entradas), true to stringResource(R.string.mapa_saidas)),
                saida,
                { saida = it },
                { if (it) "revisao_saida" else "revisao_entrada" },
            )
        }
    }
}
