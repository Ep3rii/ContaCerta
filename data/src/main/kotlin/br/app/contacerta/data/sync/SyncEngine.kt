package br.app.contacerta.data.sync

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.db.entity.SyncLogEntity
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.log.RegistroDeEventos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

/**
 * Motor de sincronização (contracts/sync-protocol.md, research R7). Um ciclo por vez ([Mutex]):
 * 1. **Push** por tabela, na ordem de [TabelaSync], em lotes de até [LOTE]; os dois lados de uma transferência
 *    vão no mesmo lote. "Enviado" só é marcado se o `updated_at` não mudou durante o envio.
 * 2. **Conflito de nome** (409) → mescla por nome: o cadastro da nuvem vence, as referências locais são
 *    reapontadas e o cadastro local é apagado (nunca existiu na nuvem); o lote é reenviado.
 * 3. **Pull** por tabela a partir do cursor (`revision`), aplicado em transação com LWW e tombstone definitivo.
 */
class SyncEngine(
    private val db: ContaCertaDatabase,
    private val remoto: RemotoSync,
    private val meta: MetadadosEscrita,
) {
    private val mutex = Mutex()
    private val _emAndamento = MutableStateFlow(false)

    /** `true` enquanto um ciclo roda (indicador "Sincronizando…" — FR-031). */
    val emAndamento: StateFlow<Boolean> = _emAndamento.asStateFlow()

    /** O pull gerou alterações locais que precisam subir ainda neste ciclo (tombstone reemitido). */
    private var reenviar = false
    private val fila = FilaDeEnvioSync(db.syncLocalDao())
    private val mescla = MesclaPorNome(db, remoto, meta)
    private val aplicador = AplicadorDeRecebidos(db, meta)

    /** Roda um ciclo completo (ou só o pull) e registra o resultado no `SyncLog`. */
    suspend fun sincronizar(apenasPull: Boolean = false): ResultadoSync =
        mutex.withLock {
            _emAndamento.value = true
            val resultado =
                try {
                    reenviar = false
                    if (!apenasPull) TabelaSync.entries.forEach { push(it) }
                    TabelaSync.entries.forEach { pull(it) }
                    if (reenviar) TabelaSync.entries.forEach { push(it) }
                    ResultadoSync.Sucesso
                } catch (e: SessaoExpiradaException) {
                    RegistroDeEventos.aviso("sincronizacao_sessao_expirada", e)
                    ResultadoSync.Falha(CODIGO_SESSAO)
                } catch (e: FalhaRemotaException) {
                    RegistroDeEventos.aviso("sincronizacao_falha_remota", e, "codigo" to e.codigo)
                    ResultadoSync.Falha(e.codigo)
                } catch (e: ConflitoUnicidadeException) {
                    RegistroDeEventos.aviso("sincronizacao_conflito_nao_resolvido", e)
                    ResultadoSync.Falha(CODIGO_CONFLITO)
                } catch (e: IOException) {
                    RegistroDeEventos.aviso("sincronizacao_sem_rede", e)
                    ResultadoSync.Falha(CODIGO_SEM_REDE)
                } catch (e: IllegalArgumentException) {
                    // Resposta em formato inesperado (ex.: SerializationException): nunca derruba o app.
                    RegistroDeEventos.falha("sincronizacao_resposta_invalida", e)
                    ResultadoSync.Falha(CODIGO_RESPOSTA_INVALIDA)
                } finally {
                    _emAndamento.value = false
                }
            db.syncDao().registrar(
                SyncLogEntity(
                    instante = meta.agora(),
                    resultado = if (resultado is ResultadoSync.Sucesso) "SUCESSO" else "ERRO",
                    codigoErro = (resultado as? ResultadoSync.Falha)?.codigo,
                ),
            )
            resultado
        }

    // ---------------------------------------------------------------- push

    private suspend fun push(tabela: TabelaSync) {
        var tentativas = 0
        var lote = fila.proximoLote(tabela)
        while (lote.isNotEmpty()) {
            tentativas++
            val enviado = enviarOuMesclar(tabela, lote, tentativas)
            // Se tudo mudou durante o envio, o próximo ciclo reenvia; evita laço infinito.
            if (enviado && tentativas > MAX_LOTES) return
            lote = fila.proximoLote(tabela)
        }
    }

    /** `false` se houve nome repetido e os cadastros foram mesclados: o lote precisa ser montado de novo. */
    private suspend fun enviarOuMesclar(
        tabela: TabelaSync,
        lote: List<PendenteSync>,
        tentativa: Int,
    ): Boolean {
        try {
            remoto.enviar(tabela, lote.map { it.json })
        } catch (e: ConflitoUnicidadeException) {
            if (tentativa > MAX_MESCLAS || !mescla.mesclarConflitos(tabela, lote)) throw e
            return false
        }
        db.withTransaction { lote.forEach { it.marcarEnviado() } }
        return true
    }

    // ---------------------------------------------------------------- pull

    private suspend fun pull(tabela: TabelaSync) {
        var cursor = db.syncDao().cursor(tabela.nome)
        while (true) {
            val recebidos = remoto.receber(tabela, cursor, LOTE_PULL)
            if (recebidos.isEmpty()) return
            db.withTransaction {
                recebidos.forEach { if (aplicador.aplicar(tabela, it)) reenviar = true }
                cursor = recebidos.maxOf { CodecSync.revision(it) }
                db.syncDao().gravarCursor(SyncCursorEntity(tabela.nome, cursor))
            }
            if (recebidos.size < LOTE_PULL) return
        }
    }

    companion object {
        /** Tamanho dos lotes de envio. */
        const val LOTE = 500

        /** Tamanho das páginas do pull. */
        const val LOTE_PULL = 1000
        private const val MAX_MESCLAS = 20
        private const val MAX_LOTES = 1_000

        /** Códigos técnicos gravados no `SyncLog`. */
        const val CODIGO_SESSAO = "sessao_expirada"
        const val CODIGO_SEM_REDE = "sem_rede"

        /** Resposta da nuvem em formato inesperado. */
        const val CODIGO_RESPOSTA_INVALIDA = "resposta_invalida"
        const val CODIGO_CONFLITO = "conflito_nao_resolvido"
    }
}
