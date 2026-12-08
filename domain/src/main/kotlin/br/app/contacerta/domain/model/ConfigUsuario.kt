package br.app.contacerta.domain.model

/** Metas da regra 50/30/20 (data-model.md › Configurações sincronizadas). A soma deve ser 100. */
data class ConfigUsuario(
    val metaNecessidadesPct: Int = 50,
    val metaDesejosPct: Int = 30,
    val metaFuturoPct: Int = 20,
) {
    val valida: Boolean
        get() =
            listOf(metaNecessidadesPct, metaDesejosPct, metaFuturoPct).all { it in 0..100 } &&
                metaNecessidadesPct + metaDesejosPct + metaFuturoPct == 100
}
