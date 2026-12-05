package br.app.contacerta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.data.sync.SyncScheduler
import br.app.contacerta.domain.model.Tema
import br.app.contacerta.ui.components.LocalOcultarValores
import br.app.contacerta.ui.navigation.ContaCertaNavHost
import br.app.contacerta.ui.onboarding.OnboardingScreen
import br.app.contacerta.ui.theme.ContaCertaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var syncScheduler: SyncScheduler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Com conta ativa: ciclo completo ao abrir/voltar ao app e pull a cada 30 s enquanto visível (SC-006).
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { syncScheduler.emPrimeiroPlano() } }
        setContent {
            val prefs by viewModel.preferencias.collectAsStateWithLifecycle()
            val escuro =
                when (prefs?.tema) {
                    Tema.CLARO -> false
                    Tema.ESCURO -> true
                    else -> isSystemInDarkTheme()
                }
            ContaCertaTheme(escuro = escuro) {
                CompositionLocalProvider(LocalOcultarValores provides (prefs?.ocultarValores == true)) {
                    Surface {
                        when {
                            prefs == null -> Unit
                            prefs?.primeiraAberturaConcluida == false -> OnboardingScreen()
                            else -> ContaCertaNavHost()
                        }
                    }
                }
            }
        }
    }
}
