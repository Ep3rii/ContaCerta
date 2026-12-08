package br.app.contacerta.di

import br.app.contacerta.BuildConfig
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.arquivos.ArquivosDoAparelhoImpl
import br.app.contacerta.data.arquivonuvem.ArquivoRemoto
import br.app.contacerta.data.arquivonuvem.SincronizacaoArquivo
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.lancamento.CarregarFormulario
import br.app.contacerta.domain.lancamento.DesfazerExclusao
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.lancamento.SalvarLancamento
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.seguranca.Autenticador
import br.app.contacerta.seguranca.AutenticadorBiometrico
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import javax.inject.Singleton
import kotlin.time.Clock

/** Data de hoje no fuso do aparelho (datas de lançamento são de calendário, sem hora). */
fun interface Hoje {
    fun data(): LocalDate
}

/** Data e hora locais de agora (ex.: nome sugerido do arquivo exportado). */
fun interface Agora {
    fun dataHora(): LocalDateTime
}

/** Casos de uso do domínio (Kotlin puro) disponibilizados para os ViewModels. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun hoje(): Hoje = Hoje { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

    @Provides
    fun agora(): Agora = Agora { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }

    @Provides
    fun salvarLancamento(repo: LancamentoRepository) = SalvarLancamento(repo)

    @Provides
    fun gerarRepeticoes(repo: LancamentoRepository) = GerarRepeticoes(repo)

    @Provides
    fun excluirLancamento(repo: LancamentoRepository) = ExcluirLancamento(repo)

    @Provides
    fun desfazerExclusao(repo: LancamentoRepository) = DesfazerExclusao(repo)

    @Provides
    fun carregarFormulario(repo: LancamentoRepository) = CarregarFormulario(repo)
}

/** Acesso a arquivos do aparelho (seletor de arquivos e compartilhamento). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ArquivosModule {
    @Binds
    abstract fun arquivos(impl: ArquivosDoAparelhoImpl): ArquivosDoAparelho
}

/** Autenticação pelo sistema (bloqueio do app); os testes de UI trocam por uma falsa. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AutenticadorModule {
    @Binds
    abstract fun autenticador(impl: AutenticadorBiometrico): Autenticador
}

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
