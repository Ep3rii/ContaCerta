package br.app.contacerta.ui.conta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.sync.AuthRepository
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.data.sync.ErroAuth
import br.app.contacerta.data.sync.NonceGoogle
import br.app.contacerta.data.sync.ResultadoAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Etapas do login por e-mail. */
enum class EtapaEntrar { EMAIL, CODIGO }

/** Estado da tela de login. */
data class EntrarUiState(
    val etapa: EtapaEntrar = EtapaEntrar.EMAIL,
    val email: String = "",
    val codigo: String = "",
    val ocupado: Boolean = false,
    val erro: ErroAuth? = null,
    val segundosReenvio: Int = 0,
    val concluido: Boolean = false,
    val googleDisponivel: Boolean = false,
)

/** Login: e-mail → código de 6 dígitos (com reenvio após 60 s) ou Google (US7, FR-028). */
@HiltViewModel
class EntrarViewModel
    @Inject
    constructor(
        private val auth: AuthRepository,
        config: ConfigNuvem,
    ) : ViewModel() {
        /** Client ID "Web" do Google para o Credential Manager. */
        val googleClientId: String = config.googleWebClientId

        private val _estado = MutableStateFlow(EntrarUiState(googleDisponivel = auth.googleDisponivel))
        val estado: StateFlow<EntrarUiState> = _estado.asStateFlow()
        private var contagem: Job? = null

        fun alterarEmail(email: String) = _estado.update { it.copy(email = email, erro = null) }

        fun alterarCodigo(codigo: String) =
            _estado.update { it.copy(codigo = codigo.filter(Char::isDigit).take(TAMANHO_CODIGO), erro = null) }

        /** Envia o código (ou reenvia, na etapa do código). */
        fun enviarCodigo() =
            executar({ auth.enviarCodigo(_estado.value.email) }) {
                _estado.update { it.copy(etapa = EtapaEntrar.CODIGO, codigo = "") }
                iniciarContagem()
            }

        fun verificar() = executar({ auth.verificarCodigo(_estado.value.email, _estado.value.codigo) }) { concluir() }

        /** Volta para digitar outro e-mail. */
        fun trocarEmail() = _estado.update { it.copy(etapa = EtapaEntrar.EMAIL, codigo = "", erro = null) }

        /** Nonce do próximo pedido ao Google. */
        fun novoNonce(): NonceGoogle = auth.novoNonce()

        /** Recebe o ID token do Credential Manager. */
        fun entrarComGoogle(
            idToken: String,
            nonce: NonceGoogle,
        ) = executar({ auth.entrarComGoogle(idToken, nonce) }) { concluir() }

        private fun concluir() = _estado.update { it.copy(concluido = true) }

        private fun executar(
            acao: suspend () -> ResultadoAuth,
            aoConcluir: () -> Unit,
        ) {
            if (_estado.value.ocupado) return
            viewModelScope.launch {
                _estado.update { it.copy(ocupado = true, erro = null) }
                val r = acao()
                _estado.update { it.copy(ocupado = false, erro = (r as? ResultadoAuth.Erro)?.erro) }
                if (r == ResultadoAuth.Ok) aoConcluir()
            }
        }

        private fun iniciarContagem() {
            contagem?.cancel()
            contagem =
                viewModelScope.launch {
                    do {
                        val s = auth.segundosParaReenviar()
                        _estado.update { it.copy(segundosReenvio = s) }
                        delay(UM_SEGUNDO_MS)
                    } while (s > 0)
                }
        }

        private companion object {
            const val TAMANHO_CODIGO = 6
            const val UM_SEGUNDO_MS = 1_000L
        }
    }
