package br.app.contacerta.data.arquivonuvem

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

/**
 * Quando sincronizar sem a pessoa pedir (spec 002, FR-009): ao abrir o app, pouco depois de uma alteração, a cada
 * [INTERVALO_ABERTO_MS] com o app aberto, ao sair dele e de hora em hora em segundo plano. Desligada, não faz nada.
 *
 * Os trabalhos não exigem rede: quem envia é o app do serviço, e o ContaCerta nem tem permissão de internet.
 */
class SincronizacaoAutomatica(
    contexto: Context,
    private val sincronizacao: SincronizacaoArquivo,
) {
    private val trabalhos by lazy { WorkManager.getInstance(contexto) }
    private val ligada: Flow<Boolean> = sincronizacao.vinculoAtual.map { it != null }.distinctUntilChanged()

    /** Liga ou cancela a conferência em segundo plano conforme o vínculo. Chamar uma vez, no escopo da aplicação. */
    fun iniciar(escopo: CoroutineScope) {
        escopo.launch { ligada.collect { if (it) agendarPeriodica() else trabalhos.cancelUniqueWork(PERIODICA) } }
    }

    /** Sincroniza enquanto a tela estiver visível. Cancelar a coroutine não interrompe uma gravação já começada. */
    suspend fun emPrimeiroPlano(): Unit =
        ligada.collectLatest { ligada ->
            if (!ligada) return@collectLatest
            try {
                while (true) conferirEEsperar()
            } finally {
                agendarAoSair()
            }
        }

    private suspend fun conferirEEsperar() {
        val resultado = withContext(NonCancellable) { sincronizacao.conferir() }
        // Depois de uma falha, as alterações continuam pendentes: sem esta espera, tentaria de novo sem parar.
        if (resultado is ResultadoArquivo.Ok) esperarNovidade() else delay(INTERVALO_ABERTO_MS)
    }

    @OptIn(FlowPreview::class)
    private suspend fun esperarNovidade() {
        withTimeoutOrNull(INTERVALO_ABERTO_MS) { sincronizacao.temAlteracoes.debounce(ESPERA_ALTERACAO_MS).first { it } }
    }

    private fun agendarAoSair() {
        val pedido =
            OneTimeWorkRequestBuilder<SincronizacaoWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RECUO_MIN, TimeUnit.MINUTES)
                .build()
        trabalhos.enqueueUniqueWork(AO_SAIR, ExistingWorkPolicy.KEEP, pedido)
    }

    private fun agendarPeriodica() {
        val pedido = PeriodicWorkRequestBuilder<SincronizacaoWorker>(PERIODO_H, TimeUnit.HOURS).build()
        trabalhos.enqueueUniquePeriodicWork(PERIODICA, ExistingPeriodicWorkPolicy.KEEP, pedido)
    }

    companion object {
        /** Com o app aberto, as novidades de outro aparelho aparecem em menos de 1 minuto (SC-004). */
        const val INTERVALO_ABERTO_MS = 45_000L

        /** Espera depois da última alteração, para juntar várias numa gravação só. */
        const val ESPERA_ALTERACAO_MS = 5_000L
        private const val PERIODO_H = 1L
        private const val RECUO_MIN = 1L
        private const val AO_SAIR = "sincronizacao-ao-sair"
        private const val PERIODICA = "sincronizacao-periodica"
    }
}
