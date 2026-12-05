package br.app.contacerta.di

import br.app.contacerta.data.di.NuvemModule
import br.app.contacerta.data.sync.CodigoInvalidoException
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.RemotoSync
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.sync.TabelaSync
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.JsonObject
import javax.inject.Singleton

/** Nuvem falsa nos testes de UI: aceita o código [CODIGO_TESTE] e guarda os envios em memória. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NuvemModule::class])
object TesteNuvemModule {
    const val CODIGO_TESTE = "123456"

    @Provides
    @Singleton
    fun config() = ConfigNuvem("https://teste.invalid", "anon", googleWebClientId = "")

    @Provides
    @Singleton
    fun remoto(): RemotoSync = RemotoEmMemoria()

    @Provides
    @Singleton
    fun provedor(): ProvedorAuth = ProvedorTeste()
}

/** Servidor mínimo: guarda o último estado de cada registro e devolve nada no pull. */
class RemotoEmMemoria : RemotoSync {
    val registros = mutableMapOf<TabelaSync, MutableList<JsonObject>>()

    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        this.registros.getOrPut(tabela) { mutableListOf() } += registros
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> = emptyList()

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? = null
}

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
