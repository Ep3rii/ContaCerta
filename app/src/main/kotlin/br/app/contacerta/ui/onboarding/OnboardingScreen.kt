package br.app.contacerta.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.components.CartaoBoasVindas
import br.app.contacerta.ui.components.LARGURA_MAXIMA
import br.app.contacerta.ui.components.OpcaoDeInicio
import br.app.contacerta.ui.components.PreviaListaSugerida
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloSecao

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val processando by viewModel.processando.collectAsStateWithLifecycle()
    val falha by viewModel.falha.collectAsStateWithLifecycle()
    val bancos by viewModel.bancos.collectAsStateWithLifecycle()
    OnboardingConteudo(
        processando = processando,
        falha = falha,
        onListaSugerida = viewModel::usarListaSugerida,
        onVazio = viewModel::comecarVazio,
        bancos = bancos,
        acoesBancos = AcoesBancos(viewModel::alternarBanco, viewModel::marcarTodos, viewModel::voltarAoInicio, viewModel::confirmarBancos),
    )
}

/** Primeira abertura (spec 008): apresentação no cartão da marca e as duas formas de começar, em cartões. */
@Composable
fun OnboardingConteudo(
    processando: Boolean,
    falha: Boolean = false,
    onListaSugerida: () -> Unit,
    onVazio: () -> Unit,
    bancos: Set<String>? = null,
    acoesBancos: AcoesBancos = AcoesBancos(),
) {
    val lista = remember { ListaSugerida.gerar() }
    val contas = lista.contas.map { it.nome to it.cor }
    val saidas = lista.categorias.filter { it.tipo == TipoCategoria.DESPESA }.joinToString(", ") { it.nome }
    val entradas = lista.categorias.filter { it.tipo == TipoCategoria.RECEITA }.joinToString(", ") { it.nome }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = LARGURA_MAXIMA).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Lista sugerida escolhida: a segunda etapa, só com os bancos (spec 016).
            if (bancos != null) {
                EscolhaDeBancos(bancos, processando, falha, acoesBancos)
                return@Column
            }
            CartaoBoasVindas(
                stringResource(R.string.onboarding_titulo),
                stringResource(R.string.onboarding_texto),
                listOf(
                    Icons.Filled.Lock to stringResource(R.string.onboarding_ponto_aparelho),
                    Icons.Filled.WifiOff to stringResource(R.string.onboarding_ponto_internet),
                    Icons.Filled.CloudSync to stringResource(R.string.onboarding_ponto_nuvem),
                ),
            )
            TituloSecao(stringResource(R.string.onboarding_comecar))
            if (falha) TextoErro(stringResource(R.string.onboarding_erro))
            OpcaoDeInicio(
                stringResource(R.string.onboarding_lista_sugerida),
                stringResource(R.string.onboarding_lista_sugerida_desc),
                onListaSugerida,
                ativo = !processando,
                recomendada = stringResource(R.string.onboarding_recomendado),
            ) {
                PreviaListaSugerida(
                    contas,
                    stringResource(R.string.onboarding_saidas, saidas),
                    stringResource(R.string.onboarding_entradas, entradas),
                    stringResource(R.string.onboarding_previa_desc, contas.joinToString(", ") { it.first }, saidas, entradas),
                )
            }
            OpcaoDeInicio(
                stringResource(R.string.onboarding_vazio),
                stringResource(R.string.onboarding_vazio_desc),
                onVazio,
                ativo = !processando,
            )
        }
    }
}
