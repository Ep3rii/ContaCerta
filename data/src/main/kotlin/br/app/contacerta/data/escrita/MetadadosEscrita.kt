package br.app.contacerta.data.escrita

/** Fornece o instante e o aparelho de cada gravação (campos de sincronização — data-model.md › Convenções). */
interface MetadadosEscrita {
    /** Instante atual em epoch ms, gravado em `created_at`/`updated_at`/`deleted_at`. */
    fun agora(): Long

    /** Garante que os próximos instantes sejam maiores que [instante], visto em outro aparelho. */
    fun avancarPara(instante: Long): Unit = Unit

    /** Identificador deste aparelho, gravado em `device_id` como último editor. */
    suspend fun deviceId(): String
}
