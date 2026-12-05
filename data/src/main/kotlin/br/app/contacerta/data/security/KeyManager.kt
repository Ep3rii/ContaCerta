package br.app.contacerta.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Chave do banco SQLCipher (research R3, ADR 0004): 256 bits aleatórios gerados na primeira abertura,
 * guardados cifrados (AES-GCM) com uma chave do Android Keystore em um arquivo privado do app.
 */
class KeyManager(
    private val context: Context,
    private val alias: String = ALIAS,
    private val nomeArquivo: String = ARQUIVO,
) {
    /** Retorna a chave do banco, criando-a na primeira chamada. */
    @Synchronized
    fun chaveDoBanco(): ByteArray {
        val arquivo = File(context.noBackupFilesDir, nomeArquivo)
        if (arquivo.exists()) return decifrar(arquivo.readBytes())
        val chave = ByteArray(TAMANHO_CHAVE).also { SecureRandom().nextBytes(it) }
        arquivo.writeBytes(cifrar(chave))
        return chave
    }

    private fun chaveDoKeystore(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gerador.init(
            KeyGenParameterSpec
                .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(TAMANHO_CHAVE * BITS_POR_BYTE)
                .build(),
        )
        return gerador.generateKey()
    }

    private fun cifrar(dados: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMACAO).apply { init(Cipher.ENCRYPT_MODE, chaveDoKeystore()) }
        return cipher.iv + cipher.doFinal(dados)
    }

    private fun decifrar(conteudo: ByteArray): ByteArray {
        val iv = conteudo.copyOfRange(0, TAMANHO_IV)
        val cipher =
            Cipher.getInstance(TRANSFORMACAO).apply {
                init(Cipher.DECRYPT_MODE, chaveDoKeystore(), GCMParameterSpec(TAG_BITS, iv))
            }
        return cipher.doFinal(conteudo.copyOfRange(TAMANHO_IV, conteudo.size))
    }

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        private const val ALIAS = "contacerta_db"
        private const val ARQUIVO = "db.key"
        private const val TRANSFORMACAO = "AES/GCM/NoPadding"
        private const val TAMANHO_CHAVE = 32
        private const val TAMANHO_IV = 12
        private const val TAG_BITS = 128
        private const val BITS_POR_BYTE = 8
    }
}
