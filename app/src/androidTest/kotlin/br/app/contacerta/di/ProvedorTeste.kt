package br.app.contacerta.di

import br.app.contacerta.data.sync.CodigoInvalidoException
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.SessaoNuvem
import kotlinx.coroutines.flow.MutableStateFlow

/** Login falso: qualquer e-mail recebe o código [TesteNuvemModule.CODIGO_TESTE]. */
class ProvedorTeste : ProvedorAuth {
    override val disponivel = true
    override val sessao = MutableStateFlow<SessaoNuvem>(SessaoNuvem.Desconectado)

    override suspend fun enviarCodigo(email: String) = Unit

    override suspend fun verificarCodigo(
        email: String,
        codigo: String,
    ) {
        if (codigo != TesteNuvemModule.CODIGO_TESTE) throw CodigoInvalidoException()
        sessao.value = SessaoNuvem.Conectado("u-teste", email)
    }

    override suspend fun entrarComGoogle(
        idToken: String,
        nonceBruto: String,
    ) = Unit

    override suspend fun sair() {
        sessao.value = SessaoNuvem.Desconectado
    }

    override suspend fun encerrarSessaoLocal() {
        sessao.value = SessaoNuvem.Desconectado
    }

    override suspend fun excluirConta() {
        sessao.value = SessaoNuvem.Desconectado
    }
}
