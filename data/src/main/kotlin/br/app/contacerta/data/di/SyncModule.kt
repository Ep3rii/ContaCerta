package br.app.contacerta.data.di

import android.content.Context
import br.app.contacerta.data.BuildConfig
import br.app.contacerta.data.arquivonuvem.ArquivoRemoto
import br.app.contacerta.data.arquivonuvem.ArquivoSaf
import br.app.contacerta.data.arquivonuvem.VinculoCifrado
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.repo.ApagarDadosLocais
import br.app.contacerta.data.sync.AuthRepository
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.data.sync.ExcluirContaRepository
import br.app.contacerta.data.sync.NuvemSupabase
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.data.sync.RemotoSupabase
import br.app.contacerta.data.sync.RemotoSync
import br.app.contacerta.data.sync.SessaoCifrada
import br.app.contacerta.data.sync.StatusSyncRepository
import br.app.contacerta.data.sync.SupabaseProvedorAuth
import br.app.contacerta.data.sync.SyncEngine
import br.app.contacerta.data.sync.SyncScheduler
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.repo.PreferenciasRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Nuvem e sincronização (US7). Os testes instrumentados substituem [NuvemModule] por um remoto falso. */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    /** Motor de sincronização: um por processo, compartilhado por worker, gatilhos e tela. */
    @Provides
    @Singleton
    fun syncEngine(
        db: ContaCertaDatabase,
        remoto: RemotoSync,
        meta: MetadadosEscrita,
    ): SyncEngine = SyncEngine(db, remoto, meta)

    /** Gatilhos da sincronização. */
    @Provides
    @Singleton
    fun syncScheduler(
        @ApplicationContext context: Context,
        db: ContaCertaDatabase,
        engine: SyncEngine,
        provedor: ProvedorAuth,
    ): SyncScheduler = SyncScheduler(context, db, engine, provedor)

    /** Estado da sincronização para a tela. */
    @Provides
    @Singleton
    fun statusSync(
        db: ContaCertaDatabase,
        engine: SyncEngine,
    ): StatusSyncRepository = StatusSyncRepository(db, engine)

    /** "Apagar todos os dados deste aparelho" (FR-035a). */
    @Provides
    @Singleton
    fun apagarDadosLocais(
        db: ContaCertaDatabase,
        preferencias: PreferenciasRepository,
        provedor: ProvedorAuth,
        vinculos: VinculoRepository,
    ): ApagarDadosLocais = ApagarDadosLocais(db, preferencias, provedor, vinculos)

    /** Vínculo com o arquivo de sincronização da pessoa (spec 002). */
    @Provides
    @Singleton
    fun vinculos(
        @ApplicationContext context: Context,
    ): VinculoRepository = VinculoCifrado(context)

    /** Arquivo no serviço escolhido pela pessoa. */
    @Provides
    @Singleton
    fun arquivoRemoto(
        @ApplicationContext context: Context,
    ): ArquivoRemoto = ArquivoSaf(context)

    /** "Excluir minha conta" (FR-035). */
    @Provides
    @Singleton
    fun excluirConta(
        provedor: ProvedorAuth,
        apagar: ApagarDadosLocais,
    ): ExcluirContaRepository = ExcluirContaRepository(provedor, apagar)

    /** Restauração do backup (FR-025a). */
    @Provides
    fun restaurarBackup(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): RestaurarBackup = RestaurarBackup(db, meta)

    /** Login e saída. */
    @Provides
    @Singleton
    fun authRepository(
        provedor: ProvedorAuth,
        db: ContaCertaDatabase,
        preferencias: PreferenciasRepository,
        config: ConfigNuvem,
    ): AuthRepository = AuthRepository(provedor, db, preferencias, config.googleWebClientId.isNotBlank())
}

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
