package br.app.contacerta.data.di

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.data.repo.ExportacaoRepository
import br.app.contacerta.data.repo.ExportacaoRepositoryImpl
import br.app.contacerta.data.repo.ImportacaoRepository
import br.app.contacerta.data.repo.ImportacaoRepositoryImpl
import br.app.contacerta.data.repo.ResumoContasRepositoryImpl
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.repo.ResumoContasRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Repositórios das histórias 4 e 5 (importação, exportação e resumo por conta). Dependem só do banco e dos
 * metadados de escrita, então valem também nos testes instrumentados, que trocam apenas o [DataModule].
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoriosModule {
    /** Movimento e saldo por conta (US5). */
    @Provides
    @Singleton
    fun resumoContas(db: ContaCertaDatabase): ResumoContasRepository = ResumoContasRepositoryImpl(db)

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
