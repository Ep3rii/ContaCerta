package br.app.contacerta.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException

/** Provedor de login em memória: o código certo é [codigoCerto]; [semRede] simula falta de conexão. */
class ProvedorAuthFalso(
    override val disponivel: Boolean = true,
) : ProvedorAuth {
    var codigoCerto = "123456"
    var codigoExpirado = false
    var semRede = false
    var limite = false
    val enviados = mutableListOf<String>()
    var googleRecebido: Pair<String, String>? = null
    var saidas = 0
    var sessoesLocaisEncerradas = 0
    var exclusoes = 0
    var falhaExclusao: Exception? = null

    override val sessao = MutableStateFlow<SessaoNuvem>(SessaoNuvem.Desconectado)

    private fun rede() {
        if (semRede) throw IOException("sem rede")
    }

    override suspend fun enviarCodigo(email: String) {
        rede()
        if (limite) throw LimiteDeEnvioException()
        enviados += email
    }

    override suspend fun verificarCodigo(
        email: String,
        codigo: String,
    ) {
        rede()
        if (codigoExpirado || codigo != codigoCerto) throw CodigoInvalidoException()
        sessao.value = SessaoNuvem.Conectado("u1", email)
    }

    override suspend fun entrarComGoogle(
        idToken: String,
        nonceBruto: String,
    ) {
        rede()
        googleRecebido = idToken to nonceBruto
        sessao.value = SessaoNuvem.Conectado("u1", "google@example.com")
    }

    override suspend fun sair() {
        saidas++
        sessao.value = SessaoNuvem.Desconectado
    }

    override suspend fun encerrarSessaoLocal() {
        sessoesLocaisEncerradas++
        sessao.value = SessaoNuvem.Desconectado
    }

    override suspend fun excluirConta() {
        rede()
        falhaExclusao?.let { throw it }
        exclusoes++
        sessao.value = SessaoNuvem.Desconectado
    }
}
