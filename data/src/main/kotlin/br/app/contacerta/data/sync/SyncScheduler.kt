package br.app.contacerta.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import br.app.contacerta.data.db.ContaCertaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Gatilhos da sincronização (contracts/sync-protocol.md, SC-006):
 * - gravação local → trabalho único com atraso de [ATRASO_GRAVACAO_S] (substitui o anterior);
 * - periódico de [PERIODO_MIN] minutos;
 * - "Sincronizar agora" → trabalho imediato;
 * - app em primeiro plano → ciclo completo ao abrir/voltar e pull a cada [INTERVALO_PULL_MS] ([emPrimeiroPlano]).
 * Todos exigem rede e só rodam com conta ativa; ao sair, os trabalhos são cancelados.
 */
class SyncScheduler(
    contexto: Context,
    private val db: ContaCertaDatabase,
    private val engine: SyncEngine,
    private val provedor: ProvedorAuth,
) {
    private val workManager by lazy { WorkManager.getInstance(contexto) }
    private val comRede = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Liga os gatilhos automáticos enquanto houver conta ativa. Chamar uma vez, no escopo da aplicação. */
    fun iniciar(escopo: CoroutineScope) {
        escopo.launch {
            provedor.sessao
                .filter { it != SessaoNuvem.Carregando }
                .map { it is SessaoNuvem.Conectado }
                .distinctUntilChanged()
                .collectLatest { conectado ->
                    if (conectado) {
                        agendarPeriodico()
                        db.syncDao().observarPendentes().collectLatest { if (it > 0) agendarAposGravacao() }
                    } else {
                        workManager.cancelAllWorkByTag(TAG)
                    }
                }
        }
    }

    /** Botão "Sincronizar agora" (FR-031). */
    fun sincronizarAgora() {
        workManager.enqueueUniqueWork(UNICO_MANUAL, ExistingWorkPolicy.REPLACE, pedido(0))
    }

    /**
     * Enquanto a tela estiver visível e houver conta: ciclo completo imediato (também logo após entrar) e
     * depois só pull a cada [INTERVALO_PULL_MS]. Cancelar a coroutine (app em segundo plano) encerra o laço.
     */
    suspend fun emPrimeiroPlano() {
        provedor.sessao
            .filter { it != SessaoNuvem.Carregando }
            .map { it is SessaoNuvem.Conectado }
            .distinctUntilChanged()
            .collectLatest { conectado ->
                if (conectado) {
                    engine.sincronizar()
                    while (true) {
                        delay(INTERVALO_PULL_MS)
                        engine.sincronizar(apenasPull = true)
                    }
                }
            }
    }

    private fun agendarAposGravacao() {
        workManager.enqueueUniqueWork(UNICO_GRAVACAO, ExistingWorkPolicy.REPLACE, pedido(ATRASO_GRAVACAO_S))
    }

    private fun agendarPeriodico() {
        val periodico =
            PeriodicWorkRequestBuilder<SyncWorker>(PERIODO_MIN, TimeUnit.MINUTES)
                .setConstraints(comRede)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_S, TimeUnit.SECONDS)
                .addTag(TAG)
                .build()
        workManager.enqueueUniquePeriodicWork(UNICO_PERIODICO, ExistingPeriodicWorkPolicy.KEEP, periodico)
    }

    private fun pedido(atrasoS: Long) =
        OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(comRede)
            .setInitialDelay(atrasoS, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_S, TimeUnit.SECONDS)
            .addTag(TAG)
            .build()

    companion object {
        /** Atraso do envio depois de uma gravação local. */
        const val ATRASO_GRAVACAO_S = 5L

        /** Período do trabalho periódico. */
        const val PERIODO_MIN = 15L

        /** Intervalo do pull com o app em primeiro plano (SC-006: ≤ 1 min). */
        const val INTERVALO_PULL_MS = 30_000L
        private const val BACKOFF_S = 30L
        private const val TAG = "sync"
        private const val UNICO_GRAVACAO = "sync-gravacao"
        private const val UNICO_PERIODICO = "sync-periodico"
        private const val UNICO_MANUAL = "sync-manual"
    }
}
