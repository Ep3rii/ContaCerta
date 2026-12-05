package br.app.contacerta.seguranca

/**
 * Quando exigir desbloqueio (FR-033, US8-1): com o bloqueio ativo, sempre que o app é aberto do zero
 * (processo novo, [saiuEm] nulo) e ao voltar do segundo plano depois de [tempoS] segundos ou mais
 * (0 = imediatamente).
 */
object BloqueioPolicy {
    /** `true` se a tela de bloqueio deve aparecer. */
    fun exigeDesbloqueio(
        ativo: Boolean,
        tempoS: Int,
        saiuEm: Long?,
        agora: Long,
    ): Boolean = ativo && (saiuEm == null || agora - saiuEm >= tempoS * MS_POR_S)

    private const val MS_POR_S = 1_000L
}
