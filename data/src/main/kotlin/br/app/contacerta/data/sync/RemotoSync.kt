package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonObject

/**
 * Acesso à nuvem usado pelo [SyncEngine]. A implementação real usa o Postgrest do Supabase
 * ([RemotoSupabase]); os testes usam um remoto em memória com as mesmas regras do servidor.
 * Registros trafegam como JSON com os nomes das colunas da nuvem (contracts/supabase-schema.sql).
 */
interface RemotoSync {
    /** Upsert de um lote. @throws ConflitoUnicidadeException se algum cadastro violar a unicidade por nome. */
    suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    )

    /** Registros com `revision` maior que [depoisDe], em ordem crescente de `revision`, até [limite]. */
    suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject>

    /** Cadastro ativo com o [nomeNorm] (e, em subcategorias, da [categoriaId]), se existir. */
    suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject?
}
