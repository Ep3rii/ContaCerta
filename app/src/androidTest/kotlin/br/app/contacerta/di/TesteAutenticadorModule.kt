package br.app.contacerta.di

import br.app.contacerta.seguranca.Autenticador
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AutenticadorModule::class])
object TesteAutenticadorModule {
    @Provides
    @Singleton
    fun autenticador(): Autenticador = AutenticadorFalso
}
