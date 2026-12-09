package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonObject
import java.io.IOException

/** [RemotoEmMemoria] com falhas simuladas e registro do que trafegou. */
class RemotoFalso : RemotoSync {
    private val nuvem = RemotoEmMemoria()

    /** Lotes recebidos, na ordem, para conferir agrupamento e tamanho. */
    val envios = mutableListOf<Pair<TabelaSync, List<JsonObject>>>()

    /** Quantos registros cada pull devolveu. */
    val recebidos = mutableListOf<Pair<TabelaSync, Int>>()

    /** Simula queda de rede. */
    var semRede = false

    /** Executado durante o envio (ex.: o usuário edita o registro enquanto ele sobe). */
    var aoEnviar: suspend (TabelaSync) -> Unit = {}

    fun registros(tabela: TabelaSync): Collection<JsonObject> = nuvem.registros(tabela)

    private fun verificarAcesso() {
        if (semRede) throw IOException("sem rede")
    }

    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        verificarAcesso()
        aoEnviar(tabela)
        nuvem.enviar(tabela, registros)
        envios += tabela to registros
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> {
        verificarAcesso()
        return nuvem.receber(tabela, depoisDe, limite).also { recebidos += tabela to it.size }
    }

    override suspend fun obter(
        tabela: TabelaSync,
        id: String,
    ): JsonObject? {
        verificarAcesso()
        return nuvem.obter(tabela, id)
    }

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? {
        verificarAcesso()
        return nuvem.buscarAtivoPorNome(tabela, nomeNorm, categoriaId)
    }
}
