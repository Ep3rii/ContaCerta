package br.app.contacerta.data.security

import android.content.Context
import java.io.File
import java.security.SecureRandom

/**
 * Chave do banco SQLCipher (research R3, ADR 0004): 256 bits aleatórios gerados na primeira abertura,
 * guardados cifrados (AES-GCM, [CifraKeystore]) com uma chave do Android Keystore em um arquivo privado do app.
 */
class CofreDaChaveDoBanco(
    private val context: Context,
    alias: String = ALIAS,
    private val nomeArquivo: String = ARQUIVO,
) {
    private val cifra = CifraKeystore(alias)

    /** Retorna a chave do banco, criando-a na primeira chamada. */
    @Synchronized
    fun chaveDoBanco(): ByteArray {
        val arquivo = File(context.noBackupFilesDir, nomeArquivo)
        if (arquivo.exists()) return cifra.decifrar(arquivo.readBytes())
        val chave = ByteArray(TAMANHO_CHAVE).also { SecureRandom().nextBytes(it) }
        arquivo.writeBytes(cifra.cifrar(chave))
        return chave
    }

    private companion object {
        const val ALIAS = "contacerta_db"
        const val ARQUIVO = "db.key"
        const val TAMANHO_CHAVE = 32
    }
}
