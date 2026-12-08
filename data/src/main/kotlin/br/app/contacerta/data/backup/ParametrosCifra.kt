package br.app.contacerta.data.backup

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
