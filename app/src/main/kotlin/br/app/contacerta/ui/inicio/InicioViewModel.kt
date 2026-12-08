package br.app.contacerta.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.di.Agora
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.ResumoContasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.LancamentosViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import timber.log.Timber
import javax.inject.Inject

/** Cumprimento conforme a hora do aparelho. */
enum class Saudacao {
    BOM_DIA,
    BOA_TARDE,
    BOA_NOITE,
    ;

    companion object {
        private const val MANHA = 5
        private const val TARDE = 12
        private const val NOITE = 18

        /** Cumprimento para a [hora] (0 a 23). */
        fun da(hora: Int): Saudacao =
            when (hora) {
                in MANHA until TARDE -> BOM_DIA
                in TARDE until NOITE -> BOA_TARDE
                else -> BOA_NOITE
            }
    }
}

/** Estado do Início (spec 003, US2). Os valores do mês são sempre do mês atual, e não do período global. */
data class InicioUiState(
    val carregando: Boolean = true,
    val saudacao: Saudacao = Saudacao.BOM_DIA,
    val mes: Periodo = Periodo.TODOS,
    val saldoTotal: Money = Money.ZERO,
    val contas: Int = 0,
    val receitas: Money = Money.ZERO,
    val despesas: Money = Money.ZERO,
    val regra: ResultadoRegra = ResultadoRegra(Money.ZERO, emptyList()),
    val ultimas: List<ItemLancamento> = emptyList(),
    /** Existe um arquivo de sincronização ligado a este aparelho. */
    val nuvemLigada: Boolean = false,
    val erro: Boolean = false,
)

/** Reúne saldo, mês atual, regra 50/30/20 e últimas transações para o Início. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InicioViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
        private val resumos: ResumoRepository,
        private val resumoContas: ResumoContasRepository,
        private val consulta: ConsultaLancamentosRepository,
        private val config: ConfigRepository,
        private val vinculos: VinculoRepository,
        private val agora: Agora,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)
        private val nuvemLigada = MutableStateFlow(false)

        val estado: StateFlow<InicioUiState> =
            combine(tentativa.flatMapLatest { dados(agora.dataHora()) }, nuvemLigada) { e, nuvem -> e.copy(nuvemLigada = nuvem) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InicioUiState())

        private fun dados(momento: LocalDateTime): Flow<InicioUiState> {
            val hoje = momento.date
            val mes = Periodo(hoje.month.number, hoje.year)
            val regra =
                combine(
                    resumos.observarResumo(mes),
                    resumos.observarDespesasPorGrupo(mes),
                    cadastros.observarGrupos(),
                    config.observar(),
                ) { resumo, porGrupo, grupos, metas -> resumo to Regra503020.calcular(resumo.receitas, porGrupo, grupos, metas) }
            return combine(
                regra,
                cadastros.observarContas(),
                resumoContas.observarSaldos(hoje),
                consulta.observarRecentes(hoje, ULTIMAS),
                cadastros.observarCategorias(),
            ) { (resumo, resultado), contas, saldos, recentes, categorias ->
                val ativas = contas.filter { !it.arquivada }
                val nomesContas = contas.associate { it.id to it.nome }
                val nomesCategorias = categorias.associate { it.id to it.nome }
                InicioUiState(
                    carregando = false,
                    saudacao = Saudacao.da(momento.hour),
                    mes = mes,
                    saldoTotal = Money.sum(ativas.map { saldos[it.id] ?: it.saldoInicial }),
                    contas = ativas.size,
                    receitas = resumo.receitas,
                    despesas = resumo.despesas,
                    regra = resultado,
                    ultimas = recentes.map { LancamentosViewModel.paraItem(it, nomesContas, nomesCategorias, hoje) },
                )
            }.catch { e ->
                Timber.w(e, "Falha ao carregar o Início")
                emit(InicioUiState(carregando = false, saudacao = Saudacao.da(momento.hour), mes = mes, erro = true))
            }
        }

        fun tentarNovamente() {
            tentativa.value++
        }

        /** Confere o vínculo com a nuvem sempre que o Início aparece: ele pode ter mudado em outra tela. */
        fun conferirNuvem() {
            viewModelScope.launch { nuvemLigada.value = vinculos.obter() != null }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val ULTIMAS = 3
        }
    }
