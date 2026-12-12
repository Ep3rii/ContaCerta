package br.app.contacerta.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.domain.seed.ListaSugerida
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Primeira abertura: lista sugerida (FR-017) ou listas vazias. Nunca cria dados de exemplo (FR-026). */
@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
        private val preferencias: PreferenciasRepository,
    ) : ViewModel() {
        private val _processando = MutableStateFlow(false)
        val processando: StateFlow<Boolean> = _processando.asStateFlow()

        private val _falha = MutableStateFlow(false)

        /** `true` se a última tentativa falhou (ex.: armazenamento cheio); a tela mostra o aviso. */
        val falha: StateFlow<Boolean> = _falha.asStateFlow()

        private val _bancos = MutableStateFlow<Set<String>?>(null)

        /** Bancos marcados na etapa de escolha (spec 016); nulo enquanto a pessoa não escolheu a lista sugerida. */
        val bancos: StateFlow<Set<String>?> = _bancos.asStateFlow()

        /** Lista sugerida: primeiro a pessoa escolhe os bancos que usa. */
        fun usarListaSugerida() {
            _bancos.value = emptySet()
        }

        fun alternarBanco(nome: String) {
            _bancos.value = _bancos.value?.let { if (nome in it) it - nome else it + nome }
        }

        /** Marca todos os bancos; com todos marcados, desmarca. */
        fun marcarTodos() {
            val todos = ListaSugerida.opcoesDeConta.map { it.first }.toSet()
            _bancos.value = if (_bancos.value == todos) emptySet() else todos
        }

        fun voltarAoInicio() {
            _bancos.value = null
        }

        /** Grava as categorias e só os bancos marcados (nenhum também vale: as contas ficam para depois). */
        fun confirmarBancos(): Unit = concluir(carregarLista = true, bancos = _bancos.value.orEmpty())

        fun comecarVazio(): Unit = concluir(carregarLista = false)

        private fun concluir(
            carregarLista: Boolean,
            bancos: Set<String>? = null,
        ) {
            if (_processando.value) return
            _processando.value = true
            _falha.value = false
            viewModelScope.launch {
                try {
                    if (carregarLista) cadastros.carregarListaSugerida(bancos)
                    preferencias.atualizar { it.copy(primeiraAberturaConcluida = true) }
                    // Se os dados forem apagados depois, a primeira abertura recomeça do início, sem a escolha antiga.
                    _bancos.value = null
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    RegistroDeEventos.aviso("falha_primeira_abertura", e)
                    _falha.value = true
                } finally {
                    _processando.value = false
                }
            }
        }
    }
