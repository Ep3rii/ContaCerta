package br.app.contacerta.data.sync

import br.app.contacerta.data.db.entity.SyncLogEntity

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
