package br.app.contacerta.di

import br.app.contacerta.seguranca.Autenticador
import br.app.contacerta.seguranca.AutenticadorBiometrico
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Autenticação pelo sistema (bloqueio do app); os testes de UI trocam por uma falsa. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AutenticadorModule {
    @Binds
    abstract fun autenticador(impl: AutenticadorBiometrico): Autenticador
}
