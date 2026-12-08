package br.app.contacerta.ui.mais

import androidx.lifecycle.ViewModel
import br.app.contacerta.ui.contas.NavegacaoLista
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Ações da aba Mais que dependem de outras abas. */
@HiltViewModel
class MaisViewModel
    @Inject
    constructor(
        private val navegacao: NavegacaoLista,
    ) : ViewModel() {
        /** "Exportar lançamentos": a aba Lançamentos abre o menu Exportar ao ser exibida. */
        fun pedirExportacao(): Unit = navegacao.pedirExportacao()
    }
