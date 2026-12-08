package br.app.contacerta.di

import br.app.contacerta.data.di.NuvemModule
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.RemotoSync
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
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
