package br.app.contacerta.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifra AES-256-GCM com uma chave não exportável do Android Keystore ([alias]). O resultado é
 * `iv (12 bytes) + texto cifrado + tag`. Usada para a chave do banco ([CofreDaChaveDoBanco]) e para a sessão
 * da nuvem (`SessaoCifrada`).
 */
class CifraKeystore(
    private val alias: String,
) {
    /** Cifra [dados] com um IV novo. */
    fun cifrar(dados: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMACAO).apply { init(Cipher.ENCRYPT_MODE, chave()) }
        return cipher.iv + cipher.doFinal(dados)
    }

    /** Decifra um conteúdo gerado por [cifrar]. @throws java.security.GeneralSecurityException se foi adulterado. */
    fun decifrar(conteudo: ByteArray): ByteArray {
        val iv = conteudo.copyOfRange(0, TAMANHO_IV)
        val cipher =
            Cipher.getInstance(TRANSFORMACAO).apply {
                init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(TAG_BITS, iv))
            }
        return cipher.doFinal(conteudo.copyOfRange(TAMANHO_IV, conteudo.size))
    }

    private fun chave(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gerador.init(
            KeyGenParameterSpec
                .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(BITS_CHAVE)
                .build(),
        )
        return gerador.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMACAO = "AES/GCM/NoPadding"
        const val TAMANHO_IV = 12
        const val TAG_BITS = 128
        const val BITS_CHAVE = 256
    }
}
