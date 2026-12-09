package br.app.contacerta.data.sync

import br.app.contacerta.data.backup.ConteudoBackup
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Estado sincronizado em memória, com as regras que o servidor aplicava: `revision` crescente, vale a versão
 * mais recente (desempate por `device_id`), exclusão definitiva e nome único entre registros ativos. Com o
 * conteúdo do arquivo de sincronização (spec 002), permite usar o [SyncEngine] sem servidor.
 */
class RemotoEmMemoria(
    inicial: ConteudoBackup? = null,
) : RemotoSync {
    private var revision = 0L

    /** `true` se o aparelho tinha algo que o conteúdo inicial não tinha: só então o arquivo precisa ser gravado. */
    var mudou = false
        private set

    private val tabelas = TabelaSync.entries.associateWith { LinkedHashMap<String, JsonObject>() }

    init {
        inicial?.let { c ->
            carregar(TabelaSync.GRUPOS, c.grupos.map(CodecSync::json))
            carregar(TabelaSync.CONTAS, c.contas.map(CodecSync::json))
            carregar(TabelaSync.CATEGORIAS, c.categorias.map(CodecSync::json))
            carregar(TabelaSync.SUBCATEGORIAS, c.subcategorias.map(CodecSync::json))
            carregar(TabelaSync.LANCAMENTOS, c.lancamentos.map(CodecSync::json))
            carregar(TabelaSync.CONFIG_USUARIO, listOfNotNull(c.config?.let(CodecSync::json)))
        }
    }

    private fun carregar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) = registros.forEach { tabelas.getValue(tabela)[chave(tabela, it)] = comRevision(it) }

    /** Registros atuais da [tabela], inclusive os excluídos. */
    fun registros(tabela: TabelaSync): Collection<JsonObject> = tabelas.getValue(tabela).values

    private fun comRevision(j: JsonObject) = JsonObject(j + ("revision" to JsonPrimitive(++revision)))

    private fun JsonObject.txt(c: String): String? = (this[c] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

    // As metas são uma linha só, sem id próprio.
    private fun chave(
        tabela: TabelaSync,
        j: JsonObject,
    ): String =
        if (tabela ==
            TabelaSync.CONFIG_USUARIO
        ) {
            "usuario"
        } else {
            requireNotNull(j.txt("id")) { "Registro sincronizado sem o campo id" }
        }

    /** O registro que fica valendo, ou `null` se [novo] não for mais recente que [antigo]. */
    private fun vencedor(
        antigo: JsonObject?,
        novo: JsonObject,
    ): JsonObject? {
        if (antigo == null) return novo
        val tNovo = CodecSync.ms(requireNotNull(novo.txt("updated_at")) { "Registro sincronizado sem o campo updated_at" })
        val tAntigo = CodecSync.ms(requireNotNull(antigo.txt("updated_at")) { "Registro sincronizado sem o campo updated_at" })
        val maisRecente = tNovo > tAntigo || (tNovo == tAntigo && novo.txt("device_id").orEmpty() > antigo.txt("device_id").orEmpty())
        return when {
            !maisRecente -> null
            antigo.txt("deleted_at") != null -> JsonObject(novo + ("deleted_at" to antigo.getValue("deleted_at")))
            else -> novo
        }
    }

    override suspend fun enviar(
        tabela: TabelaSync,
        registros: List<JsonObject>,
    ) {
        val dados = tabelas.getValue(tabela)
        val aceitos = registros.mapNotNull { novo -> vencedor(dados[chave(tabela, novo)], novo) }
        if (tabela.temNomeUnico) {
            // O lote inteiro é recusado se algum registro ativo repetir o nome de outro ativo.
            val ativos = (dados + aceitos.associateBy { chave(tabela, it) }).values.filter { it.txt("deleted_at") == null }
            if (ativos.groupBy {
                    it.txt("nome_norm") to it.txt("categoria_id")
                }.any { it.value.size > 1 }
            ) {
                throw ConflitoUnicidadeException()
            }
        }
        mudou = mudou || aceitos.isNotEmpty()
        aceitos.forEach { dados[chave(tabela, it)] = comRevision(it) }
    }

    override suspend fun receber(
        tabela: TabelaSync,
        depoisDe: Long,
        limite: Int,
    ): List<JsonObject> =
        tabelas
            .getValue(tabela)
            .values
            .filter { CodecSync.revision(it) > depoisDe }
            .sortedBy { CodecSync.revision(it) }
            .take(limite)

    override suspend fun obter(
        tabela: TabelaSync,
        id: String,
    ): JsonObject? = tabelas.getValue(tabela)[id]

    override suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject? =
        tabelas.getValue(tabela).values.firstOrNull {
            it.txt("deleted_at") == null &&
                it.txt("nome_norm") == nomeNorm &&
                (categoriaId == null || it.txt("categoria_id") == categoriaId)
        }
}
