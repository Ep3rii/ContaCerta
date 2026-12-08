package br.app.contacerta.di

import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.arquivos.ArquivosDoAparelhoImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Acesso a arquivos do aparelho (seletor de arquivos e compartilhamento). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ArquivosModule {
    @Binds
    abstract fun arquivos(impl: ArquivosDoAparelhoImpl): ArquivosDoAparelho
}
