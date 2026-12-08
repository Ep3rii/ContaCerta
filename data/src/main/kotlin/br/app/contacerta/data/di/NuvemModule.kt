package br.app.contacerta.data.di

import android.content.Context
import br.app.contacerta.data.BuildConfig
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.data.sync.NuvemSupabase
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.RemotoSupabase
import br.app.contacerta.data.sync.RemotoSync
import br.app.contacerta.data.sync.SessaoCifrada
import br.app.contacerta.data.sync.SupabaseProvedorAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Acesso real ao Supabase. */
@Module
@InstallIn(SingletonComponent::class)
object NuvemModule {
    /** Projeto Supabase deste build (vazio = sem nuvem). */
    @Provides
    @Singleton
    fun config(): ConfigNuvem = ConfigNuvem(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY, BuildConfig.GOOGLE_WEB_CLIENT_ID)

    /** Cliente Supabase com a sessão cifrada. */
    @Provides
    @Singleton
    fun nuvem(
        @ApplicationContext context: Context,
        config: ConfigNuvem,
    ): NuvemSupabase = NuvemSupabase(config, SessaoCifrada(context))

    /** Postgrest. */
    @Provides
    @Singleton
    fun remoto(nuvem: NuvemSupabase): RemotoSync = RemotoSupabase(nuvem)

    /** Supabase Auth. */
    @Provides
    @Singleton
    fun provedorAuth(nuvem: NuvemSupabase): ProvedorAuth = SupabaseProvedorAuth(nuvem)
}
