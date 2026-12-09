package br.app.contacerta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Estado global da raiz do app: preferências do aparelho (tema, ocultar valores, primeira abertura) e nomes da regra. */
@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        preferencias: PreferenciasRepository,
        config: ConfigRepository,
        private val gerarRepeticoes: GerarRepeticoes,
        private val hoje: Hoje,
    ) : ViewModel() {
        val preferencias: StateFlow<Preferencias?> =
            preferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Metas e nomes das faixas da regra, vistos por todas as telas; sem banco legível, os padrões. */
        val config: StateFlow<ConfigUsuario> =
            config.observar().catch { emit(ConfigUsuario()) }.stateIn(viewModelScope, SharingStarted.Eagerly, ConfigUsuario())

        /** Ao abrir ou voltar ao app: cria os lançamentos mensais que venceram. Uma falha fica para a próxima vez. */
        suspend fun atualizarRepeticoes() {
            gerarRepeticoes(hoje.data())?.let { RegistroDeEventos.aviso("falha_criar_repeticoes", it) }
        }
    }
