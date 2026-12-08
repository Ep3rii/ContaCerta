package br.app.contacerta.testenuvem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract.Document
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** Arquivo em teste e relatório, guardados no aparelho. O relatório não inclui nome de conta nem endereço do arquivo. */
class Teste(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("teste", Context.MODE_PRIVATE)

    val uri: Uri? get() = prefs.getString("uri", null)?.let(Uri::parse)
    val relatorio: String get() = prefs.getString("relatorio", "").orEmpty()

    @Synchronized
    fun anotar(linha: String) {
        prefs.edit().putString("relatorio", relatorio + "${hora()} $linha\n").commit()
    }

    fun limpar() {
        prefs.edit().clear().commit()
        WorkManager.getInstance(ctx).cancelAllWork()
    }

    private fun hora() = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date())

    private fun servico(u: Uri) =
        when {
            "google.android.apps.docs" in u.authority.orEmpty() -> "Google Drive"
            "skydrive" in u.authority.orEmpty() -> "OneDrive"
            "dropbox" in u.authority.orEmpty() -> "Dropbox"
            else -> u.authority.orEmpty()
        }

    /** Primeiro contato com o arquivo criado: acesso permanente, gravação, leitura, arquivo grande e encolher. */
    fun iniciar(u: Uri) {
        limpar()
        prefs.edit().putString("uri", u.toString()).commit()
        anotar("SERVIÇO: ${servico(u)} (Android ${Build.VERSION.RELEASE})")
        passo("manter o acesso ao arquivo") {
            ctx.contentResolver.takePersistableUriPermission(
                u,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            check(ctx.contentResolver.persistedUriPermissions.any { it.uri == u && it.isReadPermission && it.isWritePermission }) { "não manteve" }
            ""
        }
        passo("informações do arquivo") { informacoes(u) }
        passo("gravar e ler") { conferir("primeira gravação ${hora()}".toByteArray()) }
        passo("arquivo de 2 MB") { conferir(Random(1).nextBytes(2 * 1024 * 1024)) }
        passo("voltar a ser pequeno") { conferir(texto("CELULAR")) }
        listOf(1L, 20L).forEach { min ->
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                "segundo-plano-$min",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<GravarEmSegundoPlano>().setInitialDelay(min, TimeUnit.MINUTES).build(),
            )
        }
        anotar("Agendei gravações em segundo plano para daqui a 1 e 20 min.")
    }

    fun passo(nome: String, acao: () -> String): Boolean {
        val inicio = System.currentTimeMillis()
        return try {
            val extra = acao()
            anotar("OK $nome (${System.currentTimeMillis() - inicio} ms) $extra")
            true
        } catch (e: Exception) {
            anotar("FALHOU $nome: ${e.javaClass.simpleName}")
            false
        }
    }

    fun texto(origem: String) = "$origem ${SimpleDateFormat("dd/MM HH:mm:ss", Locale.ROOT).format(Date())}\n".toByteArray()

    fun conferir(dados: ByteArray): String {
        val modo = gravar(dados)
        val lido = ler()
        check(lido.contentEquals(dados)) { "leu ${lido.size} de ${dados.size}" }
        return "modo $modo"
    }

    private fun gravar(dados: ByteArray): String {
        val u = checkNotNull(uri)
        var erro: Exception? = null
        for (modo in listOf("wt", "rwt", "w")) {
            try {
                checkNotNull(ctx.contentResolver.openOutputStream(u, modo)).use { it.write(dados) }
                return modo
            } catch (e: Exception) {
                erro = e
            }
        }
        throw checkNotNull(erro)
    }

    fun ler(): ByteArray = checkNotNull(ctx.contentResolver.openInputStream(checkNotNull(uri))).use { it.readBytes() }

    private fun informacoes(u: Uri): String {
        val campos = arrayOf(Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS)
        return checkNotNull(ctx.contentResolver.query(u, campos, null, null, null)).use { c ->
            check(c.moveToFirst())
            fun v(n: String) = c.getColumnIndex(n).takeIf { it >= 0 && !c.isNull(it) }?.let(c::getLong)
            val f = v(Document.COLUMN_FLAGS) ?: 0
            "tamanho=${v(Document.COLUMN_SIZE) != null} data=${v(Document.COLUMN_LAST_MODIFIED) != null} " +
                "grava=${f and Document.FLAG_SUPPORTS_WRITE.toLong() != 0L} apaga=${f and Document.FLAG_SUPPORTS_DELETE.toLong() != 0L}"
        }
    }

    /** Lê a cada 5 s, por até 10 min, até o conteúdo enviado pelo computador aparecer. */
    fun esperarComputador() {
        prefs.edit().putBoolean("esperando", true).commit()
        try {
            esperar()
        } finally {
            prefs.edit().putBoolean("esperando", false).commit()
        }
    }

    val esperando: Boolean get() = prefs.getBoolean("esperando", false)

    private fun esperar() {
        val inicio = System.currentTimeMillis()
        anotar("Esperando a versão do computador...")
        while (System.currentTimeMillis() - inicio < 10 * 60_000) {
            val chegou = runCatching { ler().decodeToString().startsWith("COMPUTADOR") }.getOrDefault(false)
            if (chegou) {
                anotar("OK versão do computador chegou em ${(System.currentTimeMillis() - inicio) / 1000} s")
                passo("gravar por cima da versão do computador") { conferir(texto("CELULAR DEPOIS DO COMPUTADOR")) }
                return
            }
            Thread.sleep(5_000)
        }
        anotar("FALHOU versão do computador não chegou em 10 min")
    }
}

/** Grava com o app fechado, como a sincronização automática faria. */
class GravarEmSegundoPlano(ctx: Context, p: WorkerParameters) : Worker(ctx, p) {
    override fun doWork(): Result {
        val t = Teste(applicationContext)
        // Não grava por cima da versão do computador enquanto ela está sendo esperada.
        if (t.esperando && runAttemptCount < 6) return Result.retry()
        t.passo("gravar em segundo plano") { t.conferir(t.texto("SEGUNDO PLANO")) }
        return Result.success()
    }
}
