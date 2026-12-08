package br.app.contacerta.data.sync

import android.content.Context
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.security.CifraKeystore
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Sessão da nuvem (tokens do Supabase Auth) guardada em um arquivo privado, fora do backup do Android,
 * cifrado com uma chave do Android Keystore (research R3). Um arquivo ilegível é tratado como "sem sessão":
 * o usuário entra de novo e o uso local nunca é bloqueado.
 */
class SessaoCifrada(
    context: Context,
    alias: String = ALIAS,
    nomeArquivo: String = ARQUIVO,
) : SessionManager {
    private val arquivo = File(context.noBackupFilesDir, nomeArquivo)
    private val cifra = CifraKeystore(alias)
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun saveSession(session: UserSession): Unit =
        withContext(Dispatchers.IO) {
            val bytes = json.encodeToString(UserSession.serializer(), session).encodeToByteArray()
            arquivo.writeBytes(cifra.cifrar(bytes))
        }

    /** @throws SemSessaoSalvaException se não houver sessão legível (o Auth trata como "sem sessão"). */
    override suspend fun loadSession(): UserSession = lerSessao() ?: throw SemSessaoSalvaException()

    private suspend fun lerSessao(): UserSession? =
        withContext(Dispatchers.IO) {
            if (!arquivo.exists()) return@withContext null
            try {
                json.decodeFromString(UserSession.serializer(), cifra.decifrar(arquivo.readBytes()).decodeToString())
            } catch (e: GeneralSecurityException) {
                RegistroDeEventos.aviso("sessao_ilegivel_descartada", e)
                arquivo.delete()
                null
            } catch (e: IOException) {
                RegistroDeEventos.aviso("sessao_ilegivel_descartada", e)
                null
            } catch (e: IllegalArgumentException) {
                RegistroDeEventos.aviso("sessao_formato_antigo_descartada", e)
                arquivo.delete()
                null
            }
        }

    override suspend fun deleteSession() {
        withContext(Dispatchers.IO) { arquivo.delete() }
    }

    /** Não há sessão salva neste aparelho. */
    class SemSessaoSalvaException : IllegalStateException("Sem sessão salva")

    private companion object {
        const val ALIAS = "contacerta_sessao"
        const val ARQUIVO = "sessao.bin"
    }
}
