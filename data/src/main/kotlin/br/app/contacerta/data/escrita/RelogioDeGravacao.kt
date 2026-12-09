package br.app.contacerta.data.escrita

import java.util.concurrent.atomic.AtomicLong

/**
 * Instante de cada gravação. Nunca repete nem volta atrás, e acompanha o aparelho mais adiantado: sem isso, a correção
 * feita num aparelho com o relógio atrasado pareceria mais antiga que o valor corrigido e seria desfeita.
 */
class RelogioDeGravacao(
    private val sistema: () -> Long = System::currentTimeMillis,
) {
    private val ultimo = AtomicLong(0)

    /** Instante atual em epoch ms, sempre maior que os anteriores. */
    fun agora(): Long = ultimo.updateAndGet { maxOf(sistema(), it + 1) }

    /** Passa a contar depois de [instante]. */
    fun avancarPara(instante: Long) {
        ultimo.updateAndGet { maxOf(it, instante) }
    }
}
