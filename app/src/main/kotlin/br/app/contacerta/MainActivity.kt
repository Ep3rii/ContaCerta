package br.app.contacerta

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.data.arquivonuvem.SincronizacaoAutomatica
import br.app.contacerta.domain.model.Tema
import br.app.contacerta.seguranca.Autenticador
import br.app.contacerta.seguranca.BloqueioApp
import br.app.contacerta.seguranca.EstadoBloqueio
import br.app.contacerta.seguranca.TelaBloqueio
import br.app.contacerta.ui.cadastros.LocalConfigRegra
import br.app.contacerta.ui.components.Abertura
import br.app.contacerta.ui.components.Fundo
import br.app.contacerta.ui.components.LocalOcultarValores
import br.app.contacerta.ui.navigation.ContaCertaNavHost
import br.app.contacerta.ui.onboarding.OnboardingScreen
import br.app.contacerta.ui.periodo.ControlePeriodo
import br.app.contacerta.ui.theme.ContaCertaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var sincronizacao: SincronizacaoAutomatica

    @Inject lateinit var bloqueio: BloqueioApp

    @Inject lateinit var autenticador: Autenticador

    @Inject lateinit var periodo: ControlePeriodo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        protegerNosRecentes()
        bloqueio.iniciar()
        enableEdgeToEdge()
        // Aberto do zero, o app começa no mês de hoje, em todas as telas (spec 019, O3).
        if (savedInstanceState == null) lifecycleScope.launch { periodo.voltarAoMesAtual() }
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.atualizarRepeticoes() } }
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { sincronizacao.emPrimeiroPlano() } }
        setContent {
            val prefs by viewModel.preferencias.collectAsStateWithLifecycle()
            val config by viewModel.config.collectAsStateWithLifecycle()
            // A abertura só aparece quando o app é aberto do zero, e não ao girar a tela ou voltar para ele.
            var abrindo by rememberSaveable { mutableStateOf(savedInstanceState == null) }
            val estadoBloqueio by bloqueio.estado.collectAsStateWithLifecycle()
            val escuro =
                when (prefs?.tema) {
                    Tema.CLARO -> false
                    Tema.ESCURO -> true
                    else -> isSystemInDarkTheme()
                }
            ContaCertaTheme(escuro = escuro) {
                CompositionLocalProvider(LocalOcultarValores provides (prefs?.ocultarValores == true), LocalConfigRegra provides config) {
                    Fundo {
                        val bloqueado = estadoBloqueio != EstadoBloqueio.LIVRE
                        // O app continua composto por baixo (a navegação não se perde ao desbloquear), mas sem
                        // semântica para o TalkBack e coberto por uma camada opaca que não deixa passar toques.
                        Box(if (bloqueado) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                            when {
                                prefs == null -> Unit
                                prefs?.primeiraAberturaConcluida == false -> OnboardingScreen()
                                else -> ContaCertaNavHost()
                            }
                        }
                        if (abrindo) Abertura(pronto = prefs != null) { abrindo = false }
                        if (bloqueado) {
                            Fundo(Modifier.fillMaxSize()) {
                                if (estadoBloqueio == EstadoBloqueio.BLOQUEADO) {
                                    LaunchedEffect(Unit) { pedirDesbloqueio() }
                                    TelaBloqueio(onDesbloquear = ::pedirDesbloqueio)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun pedirDesbloqueio() {
        autenticador.autenticar(this) { ok -> if (ok) bloqueio.desbloquear() }
    }

    /** FR-034: a miniatura dos apps recentes não mostra o conteúdo (API 33+); antes disso, `FLAG_SECURE`. */
    private fun protegerNosRecentes() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
