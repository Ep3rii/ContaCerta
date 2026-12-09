package br.app.contacerta.di

import br.app.contacerta.domain.lancamento.CarregarFormulario
import br.app.contacerta.domain.lancamento.DesfazerExclusao
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.lancamento.PagarFatura
import br.app.contacerta.domain.lancamento.SalvarLancamento
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Casos de uso do domínio (Kotlin puro) disponibilizados para os ViewModels. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun hoje(): Hoje = Hoje { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

    @Provides
    fun agora(): Agora = Agora { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }

    @Provides
    fun salvarLancamento(repo: LancamentoRepository): SalvarLancamento = SalvarLancamento(repo)

    @Provides
    fun pagarFatura(repo: LancamentoRepository): PagarFatura = PagarFatura(SalvarLancamento(repo))

    @Provides
    fun garantirGrupos(cadastros: CadastroRepository): GarantirGrupos = GarantirGrupos(cadastros)

    @Provides
    fun gerarRepeticoes(repo: LancamentoRepository): GerarRepeticoes = GerarRepeticoes(repo)

    @Provides
    fun excluirLancamento(repo: LancamentoRepository): ExcluirLancamento = ExcluirLancamento(repo)

    @Provides
    fun desfazerExclusao(repo: LancamentoRepository): DesfazerExclusao = DesfazerExclusao(repo)

    @Provides
    fun carregarFormulario(repo: LancamentoRepository): CarregarFormulario = CarregarFormulario(repo)
}
