package br.app.contacerta.log

import android.util.Log
import timber.log.Timber

/**
 * Árvore de log de release (research R13, FR-036): registra só avisos e erros, com o código do evento e o tipo
 * da exceção. O resto é descartado: mensagens de bibliotecas podem conter descrições, valores ou e-mail.
 */
class ReleaseLogTree(
    private val saida: (prioridade: Int, tag: String, texto: String) -> Unit = { p, t, m -> Log.println(p, t, m) },
) : Timber.Tree() {
    override fun isLoggable(
        tag: String?,
        priority: Int,
    ): Boolean = priority >= Log.WARN

    override fun log(
        priority: Int,
        tag: String?,
        message: String,
        t: Throwable?,
    ) {
        val evento = EVENTO.find(message)?.groupValues?.get(1) ?: "sem_nome"
        saida(priority, tag ?: "ContaCerta", "evento=$evento excecao=${t?.javaClass?.simpleName ?: "nenhuma"}")
    }

    private companion object {
        val EVENTO = Regex("^evento=([a-z0-9_]+)")
    }
}
