package br.app.contacerta.data.testutil

import br.app.contacerta.data.escrita.MetadadosEscrita

/** Relógio controlável e aparelho fixo para testes. */
class MetadadosFake(
    var instante: Long = 1_000L,
    private val aparelho: String = "aparelho-teste",
) : MetadadosEscrita {
    override fun agora(): Long = instante++

    override fun avancarPara(instante: Long) {
        this.instante = maxOf(this.instante, instante + 1)
    }

    override suspend fun deviceId(): String = aparelho
}
