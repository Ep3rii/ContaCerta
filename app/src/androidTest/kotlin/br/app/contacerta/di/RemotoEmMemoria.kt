package br.app.contacerta.di

import br.app.contacerta.data.sync.RemotoSync
import br.app.contacerta.data.sync.TabelaSync
import kotlinx.serialization.json.JsonObject

/** Servidor mínimo: guarda o último estado de cada registro e devolve nada no pull. */
class RemotoEmMemoria : RemotoSync {
    val registros = mutableMapOf<TabelaSync, MutableList<JsonObject>>()

    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        this.registros.getOrPut(tabela) { mutableListOf() } += registros
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> = emptyList()

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? = null
}
