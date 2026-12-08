package br.app.contacerta.di

import br.app.contacerta.BuildConfig
import br.app.contacerta.data.arquivonuvem.ArquivoRemoto
import br.app.contacerta.data.arquivonuvem.SincronizacaoArquivo
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.escrita.MetadadosEscrita
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Backup completo com a versão do app no manifesto. */
@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    @Provides
    fun backupWriter(db: ContaCertaDatabase): BackupWriter = BackupWriter(db, BuildConfig.VERSION_NAME)

    @Provides
    @Singleton
    fun sincronizacaoArquivo(
        db: ContaCertaDatabase,
        meta: MetadadosEscrita,
        writer: BackupWriter,
        restaurar: RestaurarBackup,
        remoto: ArquivoRemoto,
        vinculos: VinculoRepository,
    ): SincronizacaoArquivo = SincronizacaoArquivo(db, meta, writer, restaurar, remoto, vinculos)
}
