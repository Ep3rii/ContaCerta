package br.app.contacerta.data.sync

import kotlinx.serialization.json.JsonObject

/** Registro pendente com o JSON a enviar e a marcação de "enviado". */
internal class PendenteSync(
    val json: JsonObject,
    /** Nome usado na mescla; `null` se o cadastro está excluído (exclusão nunca é mesclada) ou não tem nome único. */
    val nomeNorm: String? = null,
    val categoriaId: String? = null,
    val id: String,
    val marcarEnviado: suspend () -> Unit,
)
