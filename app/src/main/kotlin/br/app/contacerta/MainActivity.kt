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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.domain.model.Tema
import br.app.contacerta.ui.components.LocalOcultarValores
import br.app.contacerta.ui.navigation.ContaCertaNavHost
import br.app.contacerta.ui.onboarding.OnboardingScreen
import br.app.contacerta.ui.theme.ContaCertaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
