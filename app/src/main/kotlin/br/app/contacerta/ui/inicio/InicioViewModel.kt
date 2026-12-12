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
import br.app.contacerta.domain.calc.SeletorPeriodo
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.ResumoContasRepository
import br.app.contacerta.domain.repo.ResumoRepository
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
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import javax.inject.Inject

/** Reúne saldo, resumo do mês escolhido (o atual, ao abrir), regra 50/30/20 e últimas transações para o Início. */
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
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        /** Mês do resumo; `null` acompanha o mês de hoje. */
        private val mesEscolhido = MutableStateFlow<Periodo?>(null)

        val estado: StateFlow<InicioUiState> =
            combine(
                combine(tentativa, mesEscolhido, ::Pair).flatMapLatest { (_, mes) -> dados(agora.dataHora(), mes) },
                vinculos.observar(),
            ) { e, v ->
                val instante = agora.dataHora().toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                e.copy(nuvemLigada = v != null, avisoNuvem = v?.precisaDeAtencao(instante) == true)
            }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InicioUiState())

        private fun dados(
            momento: LocalDateTime,
            escolhido: Periodo?,
        ): Flow<InicioUiState> {
            val hoje = momento.date
            val atual = Periodo(hoje.month.number, hoje.year)
            val mes = escolhido ?: atual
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
                combine(cadastros.observarCategorias(), resumos.observarAnosComDados(), lancamentos.observarTodos(), ::Triple),
            ) { (resumo, resultado), contas, saldos, recentes, (categorias, anos, todos) ->
                // O cartão de crédito fica fora do saldo total: a compra só pesa quando a fatura é paga.
                val ativas = contas.filter { !it.arquivada && it.tipo.entraNoSaldoTotal }
                val nomesContas = contas.associate { it.id to it.nome }
                val nomesCategorias = categorias.associate { it.id to it.nome }
                InicioUiState(
                    carregando = false,
                    saudacao = Saudacao.da(momento.hour),
                    mes = atual,
                    hojePorExtenso = DataBr.porExtenso(hoje),
                    faturaParaPagar = FaturaParaPagar.proxima(contas, todos, hoje),
                    mesResumo = mes,
                    anos = anos,
                    saldoTotal = Money.sum(ativas.map { saldos[it.id] ?: it.saldoInicial }),
                    contas = ativas.size,
                    receitas = resumo.receitas,
                    despesas = resumo.despesas,
                    regra = resultado,
                    ultimas = recentes.map { LancamentosViewModel.paraItem(it, nomesContas, nomesCategorias, hoje) },
                )
            }.catch { e ->
                RegistroDeEventos.aviso("falha_carregar_inicio", e)
                emit(InicioUiState(carregando = false, saudacao = Saudacao.da(momento.hour), mes = atual, mesResumo = mes, erro = true))
            }
        }

        /** Mês anterior ([passos] negativo) ou seguinte do resumo. */
        fun moverMes(passos: Int) {
            mesEscolhido.value = SeletorPeriodo.mover(estado.value.mesResumo.takeIf { it.mes != 0 } ?: mesDeHoje(), passos)
        }

        /** Mês do resumo (1 a 12); "Todos" não se aplica ao Início e é ignorado. */
        fun escolherMes(mes: Int) {
            if (mes != 0) mesEscolhido.value = Periodo(mes, (mesEscolhido.value ?: mesDeHoje()).ano)
        }

        /** Ano do resumo, mantendo o mês; "Todos" é ignorado. */
        fun escolherAno(ano: Int) {
            if (ano != 0) mesEscolhido.value = Periodo((mesEscolhido.value ?: mesDeHoje()).mes, ano)
        }

        fun voltarAoMesAtual() {
            mesEscolhido.value = null
        }

        private fun mesDeHoje(): Periodo = agora.dataHora().date.let { Periodo(it.month.number, it.year) }

        fun tentarNovamente() {
            tentativa.value++
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val ULTIMAS = 3
        }
    }
