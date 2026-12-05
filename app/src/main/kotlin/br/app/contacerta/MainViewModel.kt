package br.app.contacerta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Estado global da raiz do app: preferências do aparelho (tema, ocultar valores, primeira abertura). */
@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        preferencias: PreferenciasRepository,
    ) : ViewModel() {
        val preferencias: StateFlow<Preferencias?> =
            preferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }
