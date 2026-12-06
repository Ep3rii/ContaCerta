package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/**
 * Nuvem em memória com as regras do esquema (contracts/supabase-schema.sql): `revision` crescente, LWW por
 * `updated_at` com desempate por `device_id`, tombstone definitivo e nome único entre registros ativos.
 * Um único usuário (a RLS é testada no pgTAP).
 */
class RemotoFalso : RemotoSync {
    private var revision = 0L
    private val tabelas = TabelaSync.entries.associateWith { LinkedHashMap<String, JsonObject>() }

    /** Lotes recebidos, na ordem, para conferir agrupamento e tamanho. */
    val envios = mutableListOf<Pair<TabelaSync, List<JsonObject>>>()

    /** Quantos registros cada pull devolveu. */
    val recebidos = mutableListOf<Pair<TabelaSync, Int>>()

    /** Simula queda de rede ou sessão expirada. */
    var semRede = false
    var sessaoExpirada = false

    /** Executado durante o envio (ex.: o usuário edita o registro enquanto ele sobe). */
    var aoEnviar: suspend (TabelaSync) -> Unit = {}

    fun registros(tabela: TabelaSync): Collection<JsonObject> = tabelas.getValue(tabela).values

    private fun JsonObject.txt(c: String): String? = (this[c] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

    private fun chave(
        tabela: TabelaSync,
        j: JsonObject,
    ): String = if (tabela == TabelaSync.CONFIG_USUARIO) "usuario" else requireNotNull(j.txt("id"))

    private fun verificarAcesso() {
        if (sessaoExpirada) throw SessaoExpiradaException()
        if (semRede) throw IOException("sem rede")
    }

    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        verificarAcesso()
        aoEnviar(tabela)
        val dados = tabelas.getValue(tabela)
        if (tabela.temNomeUnico) {
            // O lote inteiro é recusado se algum registro ativo repetir o nome de outro ativo (índice parcial).
            val simulado = LinkedHashMap(dados)
            registros.forEach { simulado[chave(tabela, it)] = it }
            val ativos = simulado.values.filter { it.txt("deleted_at") == null }
            val repetido = ativos.groupBy { it.txt("nome_norm") to it.txt("categoria_id") }.any { it.value.size > 1 }
            if (repetido) throw ConflitoUnicidadeException()
        }
        envios += tabela to registros
        registros.forEach { novo ->
            val k = chave(tabela, novo)
            val antigo = dados[k]
            if (antigo != null) {
                val tNovo = CodecSync.ms(novo.txt("updated_at")!!)
                val tAntigo = CodecSync.ms(antigo.txt("updated_at")!!)
                val descarta = tNovo < tAntigo || (tNovo == tAntigo && novo.txt("device_id")!! <= antigo.txt("device_id")!!)
                if (descarta) return@forEach
            }
            val excluido = antigo?.get("deleted_at")?.takeIf { antigo.txt("deleted_at") != null }
            val gravado =
                JsonObject(
                    novo + mapOf("revision" to JsonPrimitive(++revision)) + (excluido?.let { mapOf("deleted_at" to it) } ?: emptyMap()),
                )
            dados[k] = gravado
        }
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> {
        verificarAcesso()
        val lista =
            tabelas
                .getValue(tabela)
                .values
                .filter { it["revision"]!!.jsonPrimitive.content.toLong() > depoisDe }
                .sortedBy { it["revision"]!!.jsonPrimitive.content.toLong() }
                .take(limite)
        recebidos += tabela to lista.size
        return lista
    }

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? {
        verificarAcesso()
        return tabelas.getValue(tabela).values.firstOrNull {
            it.txt("deleted_at") == null &&
                it.txt("nome_norm") == nomeNorm &&
                (categoriaId == null || it.txt("categoria_id") == categoriaId)
        }
    }
}
