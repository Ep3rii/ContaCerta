package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonObject
import java.io.IOException

/** Tabelas sincronizáveis, na ordem do push e do pull (contracts/sync-protocol.md). */
enum class TabelaSync(
    /** Nome da tabela local e na nuvem. */
    val nome: String,
    /** Coluna usada no `on_conflict` do upsert. */
    val chaveConflito: String,
    /** `true` se a tabela tem nome único (mescla por nome — FR-030a). */
    val temNomeUnico: Boolean,
) {
    GRUPOS("grupos", "id", true),
    CONTAS("contas", "id", true),
    CATEGORIAS("categorias", "id", true),
    SUBCATEGORIAS("subcategorias", "id", true),
    LANCAMENTOS("lancamentos", "id", false),
    CONFIG_USUARIO("config_usuario", "user_id", false),
}

/** O envio violou a unicidade por nome (HTTP 409 / `23505`): o app aplica a mescla por nome. */
class ConflitoUnicidadeException(
    mensagem: String = "Nome já existe na nuvem",
) : IOException(mensagem)

/** Sem sessão válida (HTTP 401): o uso local continua e a tela pede novo login. */
class SessaoExpiradaException : IOException("Sessão expirada")

/** Erro do servidor com um código técnico (sem conteúdo do usuário), para o `SyncLog`. */
class FalhaRemotaException(
    val codigo: String,
    causa: Throwable? = null,
) : IOException("Falha remota: $codigo", causa)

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
