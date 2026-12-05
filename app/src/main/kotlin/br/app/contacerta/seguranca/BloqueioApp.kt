package br.app.contacerta.seguranca

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Estado do bloqueio do app. */
enum class EstadoBloqueio {
    /** Abertura do zero: lendo as preferências antes de mostrar qualquer dado. */
    VERIFICANDO,

    /** Exige autenticação. */
    BLOQUEADO,

    /** Liberado. */
    LIVRE,
}

/**
 * Bloqueio do app (T154, FR-033): observa o ciclo de vida do processo ([ProcessLifecycleOwner]); ao ir para
 * o segundo plano guarda o instante e, ao voltar, aplica a [BloqueioPolicy] com as preferências atuais.
 */
@Singleton
class BloqueioApp
    @Inject
    constructor(
        private val preferencias: PreferenciasRepository,
    ) : DefaultLifecycleObserver {
        private val _estado = MutableStateFlow(EstadoBloqueio.VERIFICANDO)

        /** Estado atual; a raiz do app mostra a tela de bloqueio quando [EstadoBloqueio.BLOQUEADO]. */
        val estado: StateFlow<EstadoBloqueio> = _estado.asStateFlow()
        private var atuais: Preferencias? = null
        private var saiuEm: Long? = null
        private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var iniciado = false

        /** Relógio (epoch ms); substituível em testes. */
        var relogio: () -> Long = System::currentTimeMillis

        /** Liga a observação do processo. Pode ser chamado mais de uma vez (só a primeira vale). */
        fun iniciar() {
            if (iniciado) return
            iniciado = true
            escopo.launch { preferencias.preferencias.collect { atuais = it } }
            ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        }

        override fun onStart(owner: LifecycleOwner) {
            val p = atuais
            if (p != null) {
                avaliar(p)
            } else {
                _estado.value = EstadoBloqueio.VERIFICANDO
                escopo.launch { avaliar(preferencias.preferencias.first()) }
            }
        }

        override fun onStop(owner: LifecycleOwner) {
            if (_estado.value == EstadoBloqueio.LIVRE) saiuEm = relogio()
        }

        /** Chamado depois de uma autenticação bem-sucedida. */
        fun desbloquear() {
            _estado.value = EstadoBloqueio.LIVRE
        }

        private fun avaliar(p: Preferencias) {
            if (_estado.value == EstadoBloqueio.BLOQUEADO) return
            val exige = BloqueioPolicy.exigeDesbloqueio(p.bloqueioAtivo, p.tempoBloqueioS, saiuEm, relogio())
            _estado.value = if (exige) EstadoBloqueio.BLOQUEADO else EstadoBloqueio.LIVRE
        }
    }
