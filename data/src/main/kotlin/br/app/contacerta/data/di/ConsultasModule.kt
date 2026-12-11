package br.app.contacerta.data.di

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ConsultaLancamentosRepositoryImpl
import br.app.contacerta.data.repo.RelatorioRepositoryImpl
import br.app.contacerta.data.repo.ResumoRepositoryImpl
import br.app.contacerta.domain.repo.RelatorioRepository
import br.app.contacerta.domain.repo.ResumoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Consultas só de leitura: resumos, lista filtrada e relatório completo. */
@Module
@InstallIn(SingletonComponent::class)
object ConsultasModule {
    /** Repositório das consultas de resumo (regras R1, S1, C1 e M1). */
    @Provides
    @Singleton
    fun resumoRepository(db: ContaCertaDatabase): ResumoRepository = ResumoRepositoryImpl(db)

    /** Lançamentos do relatório completo (spec 014). */
    @Provides
    @Singleton
    fun relatorioRepository(db: ContaCertaDatabase): RelatorioRepository = RelatorioRepositoryImpl(db)

    /** Lista filtrada e paginada (US3). */
    @Provides
    @Singleton
    fun consultaLancamentos(db: ContaCertaDatabase): ConsultaLancamentosRepository = ConsultaLancamentosRepositoryImpl(db)
}
