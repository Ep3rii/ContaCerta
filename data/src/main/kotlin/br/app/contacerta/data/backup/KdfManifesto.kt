package br.app.contacerta.data.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Parâmetros do PBKDF2 no manifesto. */
@Serializable
data class KdfManifesto(
    val algoritmo: String,
    val iteracoes: Int,
    @SerialName("salt_b64") val saltB64: String,
)
