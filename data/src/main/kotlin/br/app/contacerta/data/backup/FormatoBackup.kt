package br.app.contacerta.data.backup

import kotlinx.serialization.json.Json

/** Constantes do formato `.contacerta`. */
object FormatoBackup {
    /** Valor de `formato` no manifesto. */
    const val FORMATO = "contacerta-backup"

    /** Versão do formato dos backups gerados. */
    const val VERSAO_FORMATO = 1

    /** Versão mais nova que este app lê: a 2 aceita dados comprimidos e é a do arquivo de sincronização. */
    const val VERSAO_FORMATO_MAXIMA = 2

    /** Valor de `compressao` no manifesto. */
    const val GZIP = "gzip"

    /** Versão do esquema dos dados. */
    const val VERSAO_ESQUEMA = 1

    /** Extensão do arquivo. */
    const val EXTENSAO = "contacerta"

    /** Tipo MIME (ZIP). */
    const val MIME = "application/zip"
    internal const val MANIFESTO = "manifest.json"
    internal const val DADOS_ABERTOS = "data.json"
    internal const val DADOS_CIFRADOS = "data.bin"
    internal val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }
}
