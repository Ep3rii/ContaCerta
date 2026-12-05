package br.app.contacerta.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.prefs.PreferenciasRepositoryImpl
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ConsultaLancamentosRepositoryImpl
import br.app.contacerta.data.repo.ExportacaoRepository
import br.app.contacerta.data.repo.ExportacaoRepositoryImpl
import br.app.contacerta.data.repo.ImportacaoRepository
import br.app.contacerta.data.repo.ImportacaoRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.repo.ResumoRepositoryImpl
import br.app.contacerta.data.security.KeyManager
import br.app.contacerta.data.util.MetadadosEscrita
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
    /** Banco Room criptografado com a chave guardada pelo [KeyManager] (research R3). */
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): ContaCertaDatabase = DatabaseFactory.criptografado(context, KeyManager(context).chaveDoBanco())

    /** Preferências por aparelho (DataStore `preferencias`, data-model.md › Preferências); não sincronizadas. */
    @Provides
    @Singleton
    fun preferencias(
        @ApplicationContext context: Context,
    ): PreferenciasRepositoryImpl = PreferenciasRepositoryImpl(context.dataStorePreferencias)

    /** Expõe a implementação de preferências pela interface do domínio. */
    @Provides
    @Singleton
    fun preferenciasRepository(impl: PreferenciasRepositoryImpl): PreferenciasRepository = impl

    /** Instante atual (epoch ms) e `device_id` deste aparelho para os campos de sincronização de cada gravação. */
    @Provides
    @Singleton
    fun metadados(prefs: PreferenciasRepositoryImpl): MetadadosEscrita =
        object : MetadadosEscrita {
            override fun agora(): Long = System.currentTimeMillis()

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

    /** Importação de planilhas (US4). */
    @Provides
    @Singleton
    fun importacao(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): ImportacaoRepository = ImportacaoRepositoryImpl(db, meta)

    /** Exportação da lista filtrada em CSV/XLSX (US4). */
    @Provides
    @Singleton
    fun exportacao(
        db: ContaCertaDatabase,
        consulta: ConsultaLancamentosRepository,
    ): ExportacaoRepository = ExportacaoRepositoryImpl(db, consulta)
}
