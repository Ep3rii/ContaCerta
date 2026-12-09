package br.app.contacerta.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.escrita.RelogioDeGravacao
import br.app.contacerta.data.prefs.PreferenciasRepositoryImpl
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ConsultaLancamentosRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.repo.MapeamentosSalvos
import br.app.contacerta.data.repo.MapeamentosSalvosPrefs
import br.app.contacerta.data.repo.ResumoRepositoryImpl
import br.app.contacerta.data.security.CofreDaChaveDoBanco
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Injeção de dependências da camada de dados. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    /** Relógio único das gravações, compartilhado com o banco. */
    @Provides
    @Singleton
    fun relogio(): RelogioDeGravacao = RelogioDeGravacao()

    /** Banco Room criptografado com a chave guardada pelo [CofreDaChaveDoBanco] (research R3). */
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
        relogio: RelogioDeGravacao,
    ): ContaCertaDatabase = DatabaseFactory.criptografado(context, CofreDaChaveDoBanco(context).chaveDoBanco(), relogio)

    /** Preferências por aparelho (DataStore `preferencias`, data-model.md › Preferências); não sincronizadas. */
    @Provides
    @Singleton
    fun preferencias(
        @ApplicationContext context: Context,
    ): PreferenciasRepositoryImpl = PreferenciasRepositoryImpl(context.dataStorePreferencias)

    /** Ajustes de colunas da importação, guardados só neste aparelho (spec 010). */
    @Provides
    @Singleton
    fun mapeamentosSalvos(
        @ApplicationContext context: Context,
    ): MapeamentosSalvos = MapeamentosSalvosPrefs(context.getSharedPreferences("importacao_mapeamentos", Context.MODE_PRIVATE))

    /** Expõe a implementação de preferências pela interface do domínio. */
    @Provides
    @Singleton
    fun preferenciasRepository(impl: PreferenciasRepositoryImpl): PreferenciasRepository = impl

    /** Instante atual (epoch ms) e `device_id` deste aparelho para os campos de sincronização de cada gravação. */
    @Provides
    @Singleton
    fun metadados(
        prefs: PreferenciasRepositoryImpl,
        relogio: RelogioDeGravacao,
    ): MetadadosEscrita =
        object : MetadadosEscrita {
            override fun agora(): Long = relogio.agora()

            override fun avancarPara(instante: Long): Unit = relogio.avancarPara(instante)

            override suspend fun deviceId(): String = prefs.deviceId()
        }

    /** Repositório de contas, grupos, categorias e subcategorias. */
    @Provides
    @Singleton
    fun cadastroRepository(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): CadastroRepository = CadastroRepositoryImpl(db, meta)

    /** Repositório de lançamentos. */
    @Provides
    @Singleton
    fun lancamentoRepository(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): LancamentoRepository = LancamentoRepositoryImpl(db, meta)

    /** Repositório das consultas de resumo (regras R1, S1, C1 e M1). */
    @Provides
    @Singleton
    fun resumoRepository(db: ContaCertaDatabase): ResumoRepository = ResumoRepositoryImpl(db)

    /** Lista filtrada e paginada (US3). */
    @Provides
    @Singleton
    fun consultaLancamentos(db: ContaCertaDatabase): ConsultaLancamentosRepository = ConsultaLancamentosRepositoryImpl(db)
}
