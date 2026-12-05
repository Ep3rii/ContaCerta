package br.app.contacerta.log

import android.util.Log
import timber.log.Timber

/**
 * Árvore de log de release (research R13, FR-036): registra só avisos e erros, com a tag e o tipo da
 * exceção. A mensagem é descartada porque pode conter descrições, valores, nomes de contas ou e-mail.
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
        val tipo = t?.javaClass?.simpleName ?: "sem exceção"
        saida(priority, tag ?: "ContaCerta", "evento registrado ($tipo)")
    }
}
