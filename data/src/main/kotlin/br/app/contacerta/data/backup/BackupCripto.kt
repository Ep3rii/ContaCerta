package br.app.contacerta.data.backup

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Senha errada ou arquivo alterado: a tag GCM não confere e nada é restaurado. */
class SenhaIncorretaException(
    causa: Throwable? = null,
) : GeneralSecurityException("Senha incorreta ou arquivo danificado", causa)

/** Parâmetros públicos da cifra, gravados no `manifest.json` (contracts/backup-format.md). */
data class ParametrosCifra(
    val salt: ByteArray,
    val nonce: ByteArray,
    val iteracoes: Int = BackupCripto.ITERACOES,
) {
    override fun equals(other: Any?): Boolean =
        other is ParametrosCifra && salt.contentEquals(other.salt) && nonce.contentEquals(other.nonce) && iteracoes == other.iteracoes

    override fun hashCode(): Int = (salt.contentHashCode() * HASH + nonce.contentHashCode()) * HASH + iteracoes

    private companion object {
        const val HASH = 31
    }
}

/**
 * Cifra do backup com senha (ADR 0004): chave de 256 bits derivada por PBKDF2-HMAC-SHA256 com
 * [ITERACOES] iterações e salt aleatório de 16 bytes; dados cifrados com AES-256-GCM (nonce de 12 bytes,
 * tag de 128 bits). A senha nunca é gravada; sem ela o arquivo não pode ser lido.
 */
object BackupCripto {
    /** Iterações do PBKDF2 (recomendação OWASP para HMAC-SHA256). */
    const val ITERACOES = 600_000

    /** Tamanho mínimo da senha (contracts/backup-format.md). */
    const val SENHA_MINIMA = 8
    private const val TAMANHO_SALT = 16
    private const val TAMANHO_NONCE = 12
    private const val BITS_CHAVE = 256
    private const val TAG_BITS = 128

    /** Cifra [dados] com uma chave derivada de [senha]; devolve o texto cifrado e os parâmetros públicos. */
    fun cifrar(
        dados: ByteArray,
        senha: CharArray,
        iteracoes: Int = ITERACOES,
    ): Pair<ByteArray, ParametrosCifra> {
        val aleatorio = SecureRandom()
        val parametros =
            ParametrosCifra(
                ByteArray(TAMANHO_SALT).also(aleatorio::nextBytes),
                ByteArray(TAMANHO_NONCE).also(aleatorio::nextBytes),
                iteracoes,
            )
        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.ENCRYPT_MODE, chave(senha, parametros), GCMParameterSpec(TAG_BITS, parametros.nonce))
        return cipher.doFinal(dados) to parametros
    }

    /** Decifra; @throws SenhaIncorretaException se a senha estiver errada ou o conteúdo tiver sido alterado. */
    fun decifrar(
        cifrado: ByteArray,
        senha: CharArray,
        parametros: ParametrosCifra,
    ): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chave(senha, parametros), GCMParameterSpec(TAG_BITS, parametros.nonce))
        return try {
            cipher.doFinal(cifrado)
        } catch (e: AEADBadTagException) {
            throw SenhaIncorretaException(e)
        }
    }

    private fun chave(
        senha: CharArray,
        parametros: ParametrosCifra,
    ): SecretKey {
        val spec = PBEKeySpec(senha, parametros.salt, parametros.iteracoes, BITS_CHAVE)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    /** Nome do KDF no manifesto. */
    const val KDF_NOME = "PBKDF2-HMAC-SHA256"

    /** Nome da cifra no manifesto. */
    const val CIFRA_NOME = "AES-256-GCM"
    private const val KDF = "PBKDF2WithHmacSHA256"
    private const val TRANSFORMACAO = "AES/GCM/NoPadding"
}
