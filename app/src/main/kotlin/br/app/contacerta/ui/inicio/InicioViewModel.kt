package br.app.contacerta.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.di.Agora
import br.app.contacerta.domain.calc.FaturaParaPagar
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.ResumoContasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.lancamentos.LancamentosViewModel
import br.app.contacerta.ui.periodo.ControlePeriodo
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import javax.inject.Inject

/** Reúne saldo, resumo do mês de hoje, regra 50/30/20 e últimas transações para o Início. */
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
        private val lancamentos: LancamentoRepository,
        private val controlePeriodo: ControlePeriodo,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<InicioUiState> =
            combine(
                tentativa.flatMapLatest { dados(agora.dataHora()) },
                vinculos.observar(),
            ) { e, v ->
                val instante = agora.dataHora().toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                e.copy(nuvemLigada = v != null, avisoNuvem = v?.precisaDeAtencao(instante) == true)
            }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InicioUiState())

        private fun dados(momento: LocalDateTime): Flow<InicioUiState> {
            val hoje = momento.date
            // O Início é o retrato de agora: sempre o mês de hoje (spec 020); outros meses ficam nas outras abas.
            val mes = Periodo(hoje.month.number, hoje.year)
            val regra =
                combine(
                    resumos.observarResumo(mes),
                    combine(resumos.observarDespesasPorGrupo(mes), resumos.observarGuardado(mes), ::Pair),
                    cadastros.observarGrupos(),
                    config.observar(),
                ) { resumo, (porGrupo, guardado), grupos, metas ->
                    resumo to
                        Regra503020.calcular(resumo.receitas, porGrupo, grupos, metas, guardado)
                }
            return combine(
                regra,
                cadastros.observarContas(),
                resumoContas.observarSaldos(hoje),
                consulta.observarRecentes(hoje, ULTIMAS),
                combine(cadastros.observarCategorias(), lancamentos.observarTodos(), ::Pair),
            ) { (resumo, resultado), contas, saldos, recentes, (categorias, todos) ->
                // O cartão de crédito fica fora do saldo total: a compra só pesa quando a fatura é paga.
                val ativas = contas.filter { !it.arquivada && it.tipo.entraNoSaldoTotal }
                val nomesContas = contas.associate { it.id to it.nome }
                val nomesCategorias = categorias.associate { it.id to it.nome }
                InicioUiState(
                    carregando = false,
                    saudacao = Saudacao.da(momento.hour),
                    mes = mes,
                    hojePorExtenso = DataBr.porExtenso(hoje),
                    faturaParaPagar = FaturaParaPagar.proxima(contas, todos, hoje),
                    saldoTotal = Money.sum(ativas.map { saldos[it.id] ?: it.saldoInicial }),
                    contas = ativas.size,
                    receitas = resumo.receitas,
                    despesas = resumo.despesas,
                    regra = resultado,
                    ultimas = recentes.map { LancamentosViewModel.paraItem(it, nomesContas, nomesCategorias, hoje) },
                )
            }.catch { e ->
                RegistroDeEventos.aviso("falha_carregar_inicio", e)
                emit(InicioUiState(carregando = false, saudacao = Saudacao.da(momento.hour), mes = mes, erro = true))
            }
        }

        /**
         * Antes de "Ver todas" ou "Ver detalhes": o período do app passa a ser o mês de hoje, o mesmo que o Início mostra,
         * para a tela seguinte abrir nele (spec 019, O3; spec 020).
         */
        fun levarMesAtual() {
            val hoje = agora.dataHora().date
            viewModelScope.launch { controlePeriodo.usarMes(Periodo(hoje.month.number, hoje.year)) }
        }

        fun tentarNovamente() {
            tentativa.value++
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val ULTIMAS = 3
        }
    }
