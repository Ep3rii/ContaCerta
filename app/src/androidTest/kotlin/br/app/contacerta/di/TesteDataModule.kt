package br.app.contacerta.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.di.DataModule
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
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.util.UUID
import javax.inject.Singleton

/** Substitui o banco criptografado por um banco em memória nos testes de UI. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataModule::class])
object TesteDataModule {
    @Provides
    @Singleton
    fun db(
        @ApplicationContext c: Context,
    ): ContaCertaDatabase = DatabaseFactory.emMemoria(c)

    @Provides
    @Singleton
    fun prefsImpl(
        @ApplicationContext c: Context,
    ) = PreferenciasRepositoryImpl(
        PreferenceDataStoreFactory.create { c.preferencesDataStoreFile("teste-${UUID.randomUUID()}") },
    )

    @Provides
    @Singleton
    fun prefs(impl: PreferenciasRepositoryImpl): PreferenciasRepository = impl

    @Provides
    @Singleton
    fun meta(): MetadadosEscrita =
        object : MetadadosEscrita {
            override fun agora() = System.currentTimeMillis()

            override suspend fun deviceId() = "teste"
        }

    @Provides
    @Singleton
    fun cadastros(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): CadastroRepository = CadastroRepositoryImpl(db, meta)

    @Provides
    @Singleton
    fun lancamentos(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): LancamentoRepository = LancamentoRepositoryImpl(db, meta)

    @Provides
    @Singleton
    fun resumos(db: ContaCertaDatabase): ResumoRepository = ResumoRepositoryImpl(db)

    @Provides
    @Singleton
    fun consulta(db: ContaCertaDatabase): ConsultaLancamentosRepository = ConsultaLancamentosRepositoryImpl(db)

    @Provides
    @Singleton
    fun importacao(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): ImportacaoRepository = ImportacaoRepositoryImpl(db, meta)

    @Provides
    @Singleton
    fun exportacao(
        db: ContaCertaDatabase,
        consulta: ConsultaLancamentosRepository,
    ): ExportacaoRepository = ExportacaoRepositoryImpl(db, consulta)
}
