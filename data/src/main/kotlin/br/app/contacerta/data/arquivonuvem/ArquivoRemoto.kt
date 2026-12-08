package br.app.contacerta.data.arquivonuvem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

/** O serviço não mantém o acesso ao arquivo depois que o app fecha (FR-003). */
class AcessoNaoMantidoException(
    causa: Throwable? = null,
) : IOException("O serviço não mantém o acesso ao arquivo", causa)

/** Nome do arquivo e do serviço, para mostrar na tela. */
data class DescricaoArquivo(
    val nome: String,
    val servico: String,
)

/** Arquivo num serviço da pessoa, escolhido no seletor do Android. Toda falha chega como `IOException`. */
interface ArquivoRemoto {
    /** Pede acesso permanente de leitura e gravação. @throws AcessoNaoMantidoException se o serviço não oferecer. */
    suspend fun manterAcesso(uri: String)

    /** Devolve o acesso permanente; não falha se ele já não existir. */
    suspend fun soltarAcesso(uri: String)

    /** Nome do arquivo e do serviço. */
    suspend fun descrever(uri: String): DescricaoArquivo

    /** Conteúdo completo. */
    suspend fun ler(uri: String): ByteArray

    /** Substitui todo o conteúdo. */
    suspend fun gravar(
        uri: String,
        dados: ByteArray,
    )
}

/** [ArquivoRemoto] pelo Storage Access Framework: Drive, OneDrive, Dropbox ou qualquer outro serviço instalado. */
class ArquivoSaf(
    private val context: Context,
) : ArquivoRemoto {
    private val resolver get() = context.contentResolver

    override suspend fun manterAcesso(uri: String) =
        withContext(Dispatchers.IO) {
            val u = Uri.parse(uri)
            try {
                resolver.takePersistableUriPermission(u, LER_E_GRAVAR)
            } catch (e: SecurityException) {
                throw AcessoNaoMantidoException(e)
            }
            if (resolver.persistedUriPermissions.none { it.uri == u && it.isReadPermission && it.isWritePermission }) {
                throw AcessoNaoMantidoException()
            }
        }

    override suspend fun soltarAcesso(uri: String) {
        val u = Uri.parse(uri)
        if (resolver.persistedUriPermissions.any { it.uri == u }) resolver.releasePersistableUriPermission(u, LER_E_GRAVAR)
    }

    override suspend fun descrever(uri: String): DescricaoArquivo {
        val u = Uri.parse(uri)
        val nome =
            chamar {
                resolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }
        return DescricaoArquivo(nome.orEmpty(), servico(u.authority.orEmpty()))
    }

    override suspend fun ler(uri: String): ByteArray =
        chamar { (resolver.openInputStream(Uri.parse(uri)) ?: throw FileNotFoundException()).use { it.readBytes() } }

    override suspend fun gravar(
        uri: String,
        dados: ByteArray,
    ) = chamar {
        // "wt" apaga o conteúdo anterior: sem isso, um arquivo menor manteria o final do antigo.
        (resolver.openOutputStream(Uri.parse(uri), "wt") ?: throw FileNotFoundException()).use { it.write(dados) }
    }

    /** Os serviços são apps de terceiros: além de `IOException`, podem responder com erros de permissão ou de estado. */
    private suspend fun <T> chamar(bloco: () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                bloco()
            } catch (e: SecurityException) {
                throw IOException("Sem acesso ao arquivo", e)
            } catch (e: IllegalArgumentException) {
                throw IOException("O serviço recusou o pedido", e)
            } catch (e: IllegalStateException) {
                throw IOException("O serviço não respondeu", e)
            } catch (e: UnsupportedOperationException) {
                throw IOException("O serviço não permite esta operação", e)
            }
        }

    private fun servico(autoridade: String): String = SERVICOS.entries.firstOrNull { it.key in autoridade }?.value.orEmpty()

    private companion object {
        const val LER_E_GRAVAR = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val SERVICOS = mapOf("google.android.apps.docs" to "Google Drive", "skydrive" to "OneDrive", "dropbox" to "Dropbox")
    }
}
