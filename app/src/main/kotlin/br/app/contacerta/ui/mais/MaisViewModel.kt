package br.app.contacerta.ui.mais

import androidx.lifecycle.ViewModel
import br.app.contacerta.data.sync.ConfigNuvem
import br.app.contacerta.ui.contas.NavegacaoLista
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Ações da aba Mais que dependem de outras abas. */
@HiltViewModel
class MaisViewModel
    @Inject
    constructor(
        private val navegacao: NavegacaoLista,
        config: ConfigNuvem,
    ) : ViewModel() {
        /** `true` só em builds com Supabase (testes): abre a conta antiga em vez da sincronização por arquivo. */
        val contaSupabase: Boolean = config.ativa

        /** "Exportar lançamentos": a aba Lançamentos abre o menu Exportar ao ser exibida. */
        fun pedirExportacao(): Unit = navegacao.pedirExportacao()
    }
