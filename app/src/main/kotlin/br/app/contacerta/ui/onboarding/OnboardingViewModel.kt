package br.app.contacerta.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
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

        fun usarListaSugerida(): Unit = concluir(carregarLista = true)

        fun comecarVazio(): Unit = concluir(carregarLista = false)

        private fun concluir(carregarLista: Boolean) {
            if (_processando.value) return
            _processando.value = true
            _falha.value = false
            viewModelScope.launch {
                try {
                    if (carregarLista) cadastros.carregarListaSugerida()
                    preferencias.atualizar { it.copy(primeiraAberturaConcluida = true) }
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
