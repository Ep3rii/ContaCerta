package br.app.contacerta.data.sync

/** Par de nonce do login com Google: o [hash] (SHA-256 hex) vai ao Google; o [bruto], ao Supabase. */
data class NonceGoogle(
    val bruto: String,
    val hash: String,
)
