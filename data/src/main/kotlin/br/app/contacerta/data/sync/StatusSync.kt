package br.app.contacerta.data.sync

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.SyncLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Indicador de sincronização exibido ao usuário (FR-031). */
sealed interface IndicadorSync {
    /** Um ciclo está rodando. */
    data object Sincronizando : IndicadorSync

    /** Tudo enviado; [ultimoSucesso] é o instante (epoch ms) do último ciclo completo, se houver. */
    data class Sincronizado(
        val ultimoSucesso: Long?,
    ) : IndicadorSync

    /** Há alterações locais esperando rede (ou o próximo ciclo). */
    data class Pendente(
        val quantidade: Int,
        val ultimoSucesso: Long?,
    ) : IndicadorSync

    /** O último ciclo falhou por [codigo]; [sessaoExpirada] pede novo login. */
    data class Erro(
        val codigo: String,
        val sessaoExpirada: Boolean,
        val ultimoSucesso: Long?,
    ) : IndicadorSync
}

/** Estado bruto: ciclo em andamento, pendências e log (mais recente primeiro). */
data class StatusSync(
    val emAndamento: Boolean,
    val pendentes: Int,
    val log: List<SyncLogEntity>,
) {
    /** Instante do último ciclo bem-sucedido. */
    val ultimoSucesso: Long? get() = log.firstOrNull { it.resultado == SUCESSO }?.instante

    /** Ciclos com erro, mais recentes primeiro (só códigos técnicos). */
    val erros: List<SyncLogEntity> get() = log.filter { it.resultado != SUCESSO }

    /** Regra do indicador: andamento > erro do último ciclo (exceto falta de rede) > pendências > ok. */
    val indicador: IndicadorSync
        get() {
            val ultimo = log.firstOrNull()
            val codigo = ultimo?.codigoErro
            return when {
                emAndamento -> IndicadorSync.Sincronizando
                ultimo != null && ultimo.resultado != SUCESSO && codigo != SyncEngine.CODIGO_SEM_REDE ->
                    IndicadorSync.Erro(codigo ?: "desconhecido", codigo == SyncEngine.CODIGO_SESSAO, ultimoSucesso)
                pendentes > 0 || codigo == SyncEngine.CODIGO_SEM_REDE -> IndicadorSync.Pendente(pendentes, ultimoSucesso)
                else -> IndicadorSync.Sincronizado(ultimoSucesso)
            }
        }

    private companion object {
        const val SUCESSO = "SUCESSO"
    }
}

/** Observa o [StatusSync] combinando o motor e o banco. */
class StatusSyncRepository(
    private val db: ContaCertaDatabase,
    private val engine: SyncEngine,
) {
    /** Estado atual, atualizado a cada gravação local e a cada ciclo. */
    val status: Flow<StatusSync> =
        combine(engine.emAndamento, db.syncDao().observarPendentes(), db.syncDao().observarLog()) { andamento, pendentes, log ->
            StatusSync(andamento, pendentes, log)
        }
}
