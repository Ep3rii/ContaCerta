package br.app.contacerta.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Executa um ciclo do [SyncEngine] em segundo plano (contracts/sync-protocol.md › Gatilhos). Sem rede ou
 * falha temporária do servidor → `retry` (backoff exponencial do WorkManager); sessão expirada → encerra
 * sem repetir (a tela pede novo login). Sem conta, não faz nada.
 */
@HiltWorker
class SyncWorker
    @AssistedInject
    constructor(
        @Assisted contexto: Context,
        @Assisted parametros: WorkerParameters,
        private val engine: SyncEngine,
        private val provedor: ProvedorAuth,
    ) : CoroutineWorker(contexto, parametros) {
        override suspend fun doWork(): Result {
            val sessao = provedor.sessao.first { it != SessaoNuvem.Carregando }
            if (sessao !is SessaoNuvem.Conectado) return Result.success()
            return when (val r = engine.sincronizar(apenasPull = inputData.getBoolean(APENAS_PULL, false))) {
                ResultadoSync.Sucesso -> Result.success()
                is ResultadoSync.Falha ->
                    if (r.codigo == SyncEngine.CODIGO_SESSAO || runAttemptCount >= MAX_TENTATIVAS) {
                        Result.failure()
                    } else {
                        Result.retry()
                    }
            }
        }

        companion object {
            /** Entrada booleana: só receber (sem push). */
            const val APENAS_PULL = "apenas_pull"
            private const val MAX_TENTATIVAS = 10
        }
    }
