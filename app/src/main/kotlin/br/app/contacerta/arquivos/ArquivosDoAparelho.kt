package br.app.contacerta.arquivos

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** Cópia local de um arquivo escolhido pelo usuário, com o nome original (que dá a extensão). */
data class ArquivoEscolhido(
    val arquivo: File,
    val nome: String,
)

/** Acesso a arquivos fora do app: seletor de arquivos do Android (SAF) e compartilhamento (FR-022, FR-024). */
interface ArquivosDoAparelho {
    /** Copia o documento [uri] para o cache do app, para ler com acesso aleatório (.xlsx). */
    suspend fun copiarParaCache(uri: String): ArquivoEscolhido

    /** Abre para escrita o documento [uri] criado pelo usuário ("Salvar em arquivo"). */
    suspend fun abrirSaida(uri: String): OutputStream

    /** Arquivo novo no cache para compartilhar; apaga exportações anteriores. */
    fun novoArquivoParaCompartilhar(nome: String): File

    /** Uri `content://` que outros apps podem ler, para o [arquivo] criado por [novoArquivoParaCompartilhar]. */
    fun uriParaCompartilhar(arquivo: File): String

    /** Apaga uma cópia feita por [copiarParaCache]. */
    fun descartar(arquivo: ArquivoEscolhido)
}

/** Implementação com `ContentResolver` e `FileProvider`. */
@Singleton
class ArquivosDoAparelhoImpl
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : ArquivosDoAparelho {
        private val pastaImportacao get() = File(context.cacheDir, "importacao").apply { mkdirs() }
        private val pastaExportacao get() = File(context.cacheDir, "exportacoes").apply { mkdirs() }

        override suspend fun copiarParaCache(uri: String): ArquivoEscolhido =
            withContext(Dispatchers.IO) {
                val u = Uri.parse(uri)
                val nome = nomeExibido(u) ?: u.lastPathSegment?.substringAfterLast('/') ?: "planilha"
                pastaImportacao.listFiles()?.forEach { it.delete() }
                val destino = File.createTempFile("importacao", ".tmp", pastaImportacao)
                val entrada = context.contentResolver.openInputStream(u) ?: throw FileNotFoundException(uri)
                entrada.use { e -> destino.outputStream().use { e.copyTo(it) } }
                ArquivoEscolhido(destino, nome)
            }

        override suspend fun abrirSaida(uri: String): OutputStream =
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(Uri.parse(uri), "wt") ?: throw FileNotFoundException(uri)
            }

        override fun novoArquivoParaCompartilhar(nome: String): File {
            pastaExportacao.listFiles()?.forEach { it.delete() }
            return File(pastaExportacao, nome)
        }

        override fun uriParaCompartilhar(arquivo: File): String =
            FileProvider.getUriForFile(context, "${context.packageName}.arquivos", arquivo).toString()

        override fun descartar(arquivo: ArquivoEscolhido) {
            arquivo.arquivo.delete()
        }

        private fun nomeExibido(uri: Uri): String? =
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
    }
