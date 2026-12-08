package br.app.contacerta.data.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `manifest.json`: sempre aberto e sem dados financeiros (contracts/backup-format.md). */
@Serializable
data class Manifesto(
    val formato: String = FormatoBackup.FORMATO,
    @SerialName("versao_formato") val versaoFormato: Int = FormatoBackup.VERSAO_FORMATO,
    @SerialName("versao_esquema") val versaoEsquema: Int = FormatoBackup.VERSAO_ESQUEMA,
    @SerialName("gerado_em") val geradoEm: String,
    @SerialName("app_versao") val appVersao: String,
    val cifrado: Boolean,
    val kdf: KdfManifesto? = null,
    val cifra: CifraManifesto? = null,
    val contagens: Map<String, Int> = emptyMap(),
    /** `gzip` quando os dados são comprimidos antes de cifrar (formato 2, arquivo de sincronização). */
    val compressao: String? = null,
)
