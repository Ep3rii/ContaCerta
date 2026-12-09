package br.app.contacerta.data.arquivonuvem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

/** [ArquivoRemoto] pelo Storage Access Framework: Drive, OneDrive, Dropbox ou qualquer outro serviço instalado. */
class ArquivoSaf(
    private val context: Context,
) : ArquivoRemoto {
    private val resolver get() = context.contentResolver

    override suspend fun manterAcesso(uri: String): Unit =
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

    override suspend fun versao(uri: String): Long? =
        chamar {
            resolver.query(Uri.parse(uri), arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0).takeIf { it > 0 } else null
            }
        }

    override suspend fun apagar(uri: String): Unit =
        chamar {
            if (!DocumentsContract.deleteDocument(resolver, Uri.parse(uri))) throw IOException("O serviço não apagou o arquivo")
        }

    override suspend fun ler(uri: String): ByteArray =
        chamar { (resolver.openInputStream(Uri.parse(uri)) ?: throw semResposta("leitura")).use { it.readBytes() } }

    override suspend fun gravar(
        uri: String,
        dados: ByteArray,
    ): Unit =
        chamar {
            // "wt" apaga o conteúdo anterior: sem isso, um arquivo menor manteria o final do antigo.
            (resolver.openOutputStream(Uri.parse(uri), "wt") ?: throw semResposta("gravação")).use { it.write(dados) }
        }

    /** Os serviços são apps de terceiros: além de `IOException`, podem responder com erros de permissão ou de estado. */
    private suspend fun <T> chamar(bloco: () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                bloco()
            } catch (e: SecurityException) {
                throw ArquivoInacessivelException(e)
            } catch (e: FileNotFoundException) {
                throw ArquivoInacessivelException(e)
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

/** O endereço fica de fora da mensagem: pode conter o e-mail da conta no serviço. */
private fun semResposta(operacao: String): FileNotFoundException =
    FileNotFoundException("O serviço não abriu o arquivo para $operacao: esperado um arquivo existente e acessível")
