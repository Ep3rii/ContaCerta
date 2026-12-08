package br.app.contacerta.data.log

import android.util.Log
import timber.log.Timber

/**
 * Logs estruturados: `evento=<codigo> chave=valor`. Os campos são só códigos técnicos (tabela, código de erro):
 * nunca nomes, descrições, valores, senhas ou endereços de arquivo (constituição, I e VIII.13).
 */
object RegistroDeEventos {
    private val CODIGO = Regex("[a-z0-9_]+")

    /** Fato esperado, útil só na depuração. */
    fun informacao(
        evento: String,
        erro: Throwable? = null,
        vararg campos: Pair<String, String>,
    ): Unit = registrar(Log.INFO, evento, erro, campos)

    /** Falha tratada: o app continua funcionando. */
    fun aviso(
        evento: String,
        erro: Throwable? = null,
        vararg campos: Pair<String, String>,
    ): Unit = registrar(Log.WARN, evento, erro, campos)

    /** Situação que não deveria acontecer. */
    fun falha(
        evento: String,
        erro: Throwable? = null,
        vararg campos: Pair<String, String>,
    ): Unit = registrar(Log.ERROR, evento, erro, campos)

    private fun registrar(
        prioridade: Int,
        evento: String,
        erro: Throwable?,
        campos: Array<out Pair<String, String>>,
    ) {
        require(CODIGO.matches(evento)) { "Nome de evento inválido: esperado um código como sincronizacao_falhou" }
        val texto = (listOf("evento" to evento) + campos).joinToString(" ") { (chave, valor) -> "$chave=$valor" }
        Timber.tag("ContaCerta").log(prioridade, erro, "%s", texto)
    }
}
