package br.app.contacerta.data.di

import android.content.Context
import br.app.contacerta.data.arquivonuvem.ArquivoRemoto
import br.app.contacerta.data.arquivonuvem.ArquivoSaf
import br.app.contacerta.data.arquivonuvem.SincronizacaoArquivo
import br.app.contacerta.data.arquivonuvem.SincronizacaoAutomatica
import br.app.contacerta.data.arquivonuvem.VinculoCifrado
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.repo.ApagarDadosLocais
import br.app.contacerta.data.repo.LancamentosExcluidos
import br.app.contacerta.domain.repo.PreferenciasRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Sincronização por arquivo (spec 002), restauração e limpeza dos dados. */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    /** "Apagar todos os dados deste aparelho" (FR-035a). */
    @Provides
    @Singleton
    fun apagarDadosLocais(
        db: ContaCertaDatabase,
        preferencias: PreferenciasRepository,
        vinculos: VinculoRepository,
    ): ApagarDadosLocais = ApagarDadosLocais(db, preferencias, vinculos)

    /** Vínculo com o arquivo de sincronização da pessoa (spec 002). */
    @Provides
    @Singleton
    fun vinculos(
        @ApplicationContext context: Context,
    ): VinculoRepository = VinculoCifrado(context)

    /** Sincronização sem a pessoa pedir. */
    @Provides
    @Singleton
    fun sincronizacaoAutomatica(
        @ApplicationContext context: Context,
        sincronizacao: SincronizacaoArquivo,
    ): SincronizacaoAutomatica = SincronizacaoAutomatica(context, sincronizacao)

    /** Recuperação de lançamentos excluídos. */
    @Provides
    fun lancamentosExcluidos(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): LancamentosExcluidos = LancamentosExcluidos(db, meta)

    /** Arquivo no serviço escolhido pela pessoa. */
    @Provides
    @Singleton
    fun arquivoRemoto(
        @ApplicationContext context: Context,
    ): ArquivoRemoto = ArquivoSaf(context)

    /** Restauração do backup (FR-025a). */
    @Provides
    fun restaurarBackup(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
    ): RestaurarBackup = RestaurarBackup(db, meta)
}
