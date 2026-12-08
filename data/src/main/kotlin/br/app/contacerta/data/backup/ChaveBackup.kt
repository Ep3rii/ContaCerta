package br.app.contacerta.data.backup

import javax.crypto.SecretKey

/**
 * Chave já derivada da senha. O arquivo de sincronização a reutiliza, com um nonce novo a cada gravação, para
 * não repetir a derivação (lenta de propósito) nem guardar a senha.
 */
class ChaveBackup(
    val chave: SecretKey,
    val salt: ByteArray,
    val iteracoes: Int,
)
