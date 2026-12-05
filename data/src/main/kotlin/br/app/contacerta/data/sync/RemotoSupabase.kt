package br.app.contacerta.data.sync

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * [RemotoSync] sobre o Postgrest do Supabase (contracts/supabase-schema.sql). O servidor aplica RLS por
 * `user_id`, LWW, tombstone definitivo e `revision` nos gatilhos; aqui só se traduzem os erros:
 * - `23505` ou HTTP 409 → [ConflitoUnicidadeException] (mescla por nome);
 * - HTTP 401 ou sem sessão → [SessaoExpiradaException];
 * - falha de rede → `IOException` (estado "Pendente");
 * - demais → [FalhaRemotaException] com o código técnico.
 */
class RemotoSupabase(
    private val nuvem: NuvemSupabase,
) : RemotoSync {
    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        chamar { cliente ->
            cliente.postgrest.from(tabela.nome).upsert(JsonArray(registros)) {
                onConflict = tabela.chaveConflito
            }
        }
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> =
        chamar { cliente ->
            cliente.postgrest
                .from(tabela.nome)
                .select {
                    filter { gt(COLUNA_REVISION, depoisDe) }
                    order(COLUNA_REVISION, Order.ASCENDING)
                    limit(limite.toLong())
                }.decodeList<JsonObject>()
        }

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? =
        chamar { cliente ->
            cliente.postgrest
                .from(tabela.nome)
                .select {
                    filter {
                        eq("nome_norm", nomeNorm)
                        exact("deleted_at", null)
                        if (categoriaId != null) eq("categoria_id", categoriaId)
                    }
                    limit(1)
                }.decodeList<JsonObject>()
                .firstOrNull()
        }

    private suspend fun <T> chamar(bloco: suspend (SupabaseClient) -> T): T {
        val cliente = clienteComSessao()
        return try {
            bloco(cliente)
        } catch (e: RestException) {
            throw traduzir(e)
        }
    }

    private fun clienteComSessao(): SupabaseClient {
        val cliente = nuvem.cliente ?: throw FalhaRemotaException(CODIGO_SEM_NUVEM)
        if (cliente.auth.currentSessionOrNull() == null) throw SessaoExpiradaException()
        return cliente
    }

    private fun traduzir(e: RestException): Exception {
        val codigoPg = (e as? PostgrestRestException)?.code
        return when {
            codigoPg == PG_UNICIDADE || e.statusCode == HTTP_CONFLITO -> ConflitoUnicidadeException()
            e.statusCode == HTTP_NAO_AUTORIZADO -> SessaoExpiradaException()
            codigoPg != null -> FalhaRemotaException("PG_$codigoPg", e)
            else -> FalhaRemotaException("HTTP_${e.statusCode}", e)
        }
    }

    companion object {
        /** Build sem projeto Supabase configurado. */
        const val CODIGO_SEM_NUVEM = "SEM_NUVEM"
        private const val COLUNA_REVISION = "revision"
        private const val PG_UNICIDADE = "23505"
        private const val HTTP_CONFLITO = 409
        private const val HTTP_NAO_AUTORIZADO = 401
    }
}
