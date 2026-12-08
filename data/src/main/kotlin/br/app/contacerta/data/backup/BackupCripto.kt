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
 * Chave já derivada da senha. O arquivo de sincronização a reutiliza, com um nonce novo a cada gravação, para
 * não repetir a derivação (lenta de propósito) nem guardar a senha.
 */
class ChaveBackup(
    val chave: SecretKey,
    val salt: ByteArray,
    val iteracoes: Int,
)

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
        return cifrar(dados, novaChave(senha, iteracoes))
    }

    /** Deriva uma chave nova de [senha], com salt aleatório. */
    fun novaChave(
        senha: CharArray,
        iteracoes: Int = ITERACOES,
    ): ChaveBackup {
        val salt = ByteArray(TAMANHO_SALT).also(SecureRandom()::nextBytes)
        return ChaveBackup(derivar(senha, salt, iteracoes), salt, iteracoes)
    }

    /** Deriva a chave de um arquivo existente, com o salt e as iterações do manifesto dele. */
    fun chaveDe(
        senha: CharArray,
        parametros: ParametrosCifra,
    ): ChaveBackup = ChaveBackup(derivar(senha, parametros.salt, parametros.iteracoes), parametros.salt, parametros.iteracoes)

    /** Cifra [dados] com uma [chave] já derivada e um nonce novo. */
    fun cifrar(
        dados: ByteArray,
        chave: ChaveBackup,
    ): Pair<ByteArray, ParametrosCifra> {
        val parametros = ParametrosCifra(chave.salt, ByteArray(TAMANHO_NONCE).also(SecureRandom()::nextBytes), chave.iteracoes)
        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.ENCRYPT_MODE, chave.chave, GCMParameterSpec(TAG_BITS, parametros.nonce))
        return cipher.doFinal(dados) to parametros
    }

    /** Decifra; @throws SenhaIncorretaException se a senha estiver errada ou o conteúdo tiver sido alterado. */
    fun decifrar(
        cifrado: ByteArray,
        senha: CharArray,
        parametros: ParametrosCifra,
    ): ByteArray = decifrar(cifrado, derivar(senha, parametros.salt, parametros.iteracoes), parametros)

    /** Decifra com a [chave] já derivada; @throws SenhaIncorretaException se ela não for a do arquivo. */
    fun decifrar(
        cifrado: ByteArray,
        chave: SecretKey,
        parametros: ParametrosCifra,
    ): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chave, GCMParameterSpec(TAG_BITS, parametros.nonce))
        return try {
            cipher.doFinal(cifrado)
        } catch (e: AEADBadTagException) {
            throw SenhaIncorretaException(e)
        }
    }

    private fun derivar(
        senha: CharArray,
        salt: ByteArray,
        iteracoes: Int,
    ): SecretKey {
        val spec = PBEKeySpec(senha, salt, iteracoes, BITS_CHAVE)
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
