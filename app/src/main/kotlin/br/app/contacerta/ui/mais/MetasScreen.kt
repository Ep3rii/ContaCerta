package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.app.contacerta.R
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.ui.cadastros.rotulo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** Identificadores da tela de metas para testes de UI. */
object TagsMetas {
    const val SALVAR = "metas_salvar"
    const val SOMA = "metas_soma"
    const val PADRAO = "metas_padrao"

    fun campo(f: FaixaRegra) = "metas_${f.name}"
}

/** Estado do formulário de metas (texto de cada campo, em pontos percentuais). */
data class MetasUiState(
    val carregando: Boolean = true,
    val necessidades: String = "",
    val desejos: String = "",
    val futuro: String = "",
    val erroGravacao: Boolean = false,
) {
    /** Metas digitadas, ou `null` se algum campo não for um número inteiro. */
    val config: ConfigUsuario?
        get() {
            val n = necessidades.toIntOrNull() ?: return null
            val d = desejos.toIntOrNull() ?: return null
            val f = futuro.toIntOrNull() ?: return null
            return ConfigUsuario(n, d, f)
        }

    /** Soma dos campos preenchidos. */
    val soma: Int get() = listOf(necessidades, desejos, futuro).sumOf { it.toIntOrNull() ?: 0 }

    /** Pode salvar: os três campos válidos e somando 100% (US6-5). */
    val valido: Boolean get() = config?.valida == true
}

/** Ajuste das metas da regra 50/30/20 (US6-5, FR-019). */
@HiltViewModel
class MetasViewModel
    @Inject
    constructor(
        private val config: ConfigRepository,
    ) : ViewModel() {
        private val _estado = MutableStateFlow(MetasUiState())
        val estado: StateFlow<MetasUiState> = _estado
        private val _salvo = Channel<Unit>(Channel.BUFFERED)
        val salvo = _salvo.receiveAsFlow()

        init {
            viewModelScope.launch { preencher(config.observar().first()) }
        }

        private fun preencher(c: ConfigUsuario) {
            _estado.value = MetasUiState(false, c.metaNecessidadesPct.toString(), c.metaDesejosPct.toString(), c.metaFuturoPct.toString())
        }

        fun alterar(
            faixa: FaixaRegra,
            texto: String,
        ) {
            val numero = texto.filter { it.isDigit() }.take(MAX_DIGITOS)
            _estado.update {
                when (faixa) {
                    FaixaRegra.NECESSIDADES -> it.copy(necessidades = numero)
                    FaixaRegra.DESEJOS -> it.copy(desejos = numero)
                    FaixaRegra.FUTURO -> it.copy(futuro = numero)
                    FaixaRegra.NENHUMA -> it
                }.copy(erroGravacao = false)
            }
        }

        /** Volta os campos para 50/30/20 (sem salvar). */
        fun restaurarPadrao() = preencher(ConfigUsuario())

        fun salvar() {
            val c = _estado.value.config?.takeIf { it.valida } ?: return
            viewModelScope.launch {
                try {
                    config.salvar(c)
                    _salvo.send(Unit)
                } catch (e: FalhaDeGravacaoException) {
                    Timber.w(e, "Falha ao salvar metas")
                    _estado.update { it.copy(erroGravacao = true) }
                }
            }
        }

        private companion object {
            const val MAX_DIGITOS = 3
        }
    }

/** Tela de metas: três percentuais que precisam somar 100%. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetasScreen(
    onConcluir: () -> Unit,
    viewModel: MetasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.salvo.collect { onConcluir() } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.metas_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onConcluir) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding ->
        if (!estado.carregando) {
            MetasConteudo(
                estado,
                viewModel::alterar,
                viewModel::salvar,
                viewModel::restaurarPadrao,
                Modifier.padding(padding),
            )
        }
    }
}

/** Formulário de metas sem estado (usado também nos screenshots). */
@Composable
fun MetasConteudo(
    estado: MetasUiState,
    onAlterar: (FaixaRegra, String) -> Unit,
    onSalvar: () -> Unit,
    onPadrao: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.metas_texto), style = MaterialTheme.typography.bodyMedium)
        listOf(
            FaixaRegra.NECESSIDADES to estado.necessidades,
            FaixaRegra.DESEJOS to estado.desejos,
            FaixaRegra.FUTURO to estado.futuro,
        ).forEach { (faixa, texto) ->
            OutlinedTextField(
                value = texto,
                onValueChange = { onAlterar(faixa, it) },
                label = { Text(stringResource(faixa.rotulo())) },
                suffix = { Text("%") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag(TagsMetas.campo(faixa)),
            )
        }
        val textoSoma =
            if (estado.valido) stringResource(R.string.metas_soma, estado.soma) else stringResource(R.string.metas_erro_soma, estado.soma)
        Text(
            textoSoma,
            color = if (estado.valido) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(TagsMetas.SOMA).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (estado.erroGravacao) Text(stringResource(R.string.cadastro_erro_gravacao), color = MaterialTheme.colorScheme.error)
        Button(onClick = onSalvar, enabled = estado.valido, modifier = Modifier.fillMaxWidth().testTag(TagsMetas.SALVAR)) {
            Text(stringResource(R.string.salvar))
        }
        TextButton(onClick = onPadrao, modifier = Modifier.testTag(TagsMetas.PADRAO)) { Text(stringResource(R.string.metas_padrao)) }
    }
}
