package br.app.contacerta.data.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Parâmetros do AES-GCM no manifesto. */
@Serializable
data class CifraManifesto(
    val algoritmo: String,
    @SerialName("nonce_b64") val nonceB64: String,
    @SerialName("tag_bits") val tagBits: Int,
)
