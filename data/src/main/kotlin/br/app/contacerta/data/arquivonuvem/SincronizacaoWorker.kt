package br.app.contacerta.data.arquivonuvem

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Sincroniza em segundo plano. Uma falha passageira é repetida mais tarde; as outras esperam a pessoa agir. */
@HiltWorker
class SincronizacaoWorker
    @AssistedInject
    constructor(
        @Assisted contexto: Context,
        @Assisted parametros: WorkerParameters,
        private val sincronizacao: SincronizacaoArquivo,
    ) : CoroutineWorker(contexto, parametros) {
        override suspend fun doWork(): Result {
            if (sincronizacao.vinculo() == null) return Result.success()
            return when (sincronizacao.conferir()) {
                is ResultadoArquivo.GravacaoPendente, ResultadoArquivo.Falha ->
                    if (runAttemptCount < MAX_TENTATIVAS) Result.retry() else Result.success()
                else -> Result.success()
            }
        }

        private companion object {
            const val MAX_TENTATIVAS = 5
        }
    }
