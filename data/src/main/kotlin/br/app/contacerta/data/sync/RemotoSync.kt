package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonObject

/**
 * O outro lado da sincronização, para o [SyncEngine]: o conteúdo do arquivo da pessoa, carregado em [RemotoEmMemoria].
 * Os registros são JSON com os mesmos nomes de campos do backup.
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

    /** Registro com o [id], ativo ou excluído, ou `null` se o outro lado não o conhece. */
    suspend fun obter(
        tabela: TabelaSync,
        id: String,
    ): JsonObject?

    /** Cadastro ativo com o [nomeNorm] (e, em subcategorias, da [categoriaId]), se existir. */
    suspend fun buscarAtivoPorNome(
        tabela: TabelaSync,
        nomeNorm: String,
        categoriaId: String?,
    ): JsonObject?
}
