package br.app.contacerta.data.sync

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
