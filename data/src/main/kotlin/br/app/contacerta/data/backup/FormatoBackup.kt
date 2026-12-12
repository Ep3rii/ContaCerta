package br.app.contacerta.data.backup

import kotlinx.serialization.json.Json

/** Constantes do formato `.contacerta`. */
object FormatoBackup {
    /** Valor de `formato` no manifesto. */
    const val FORMATO = "contacerta-backup"

    /** Versão do formato dos backups gerados. */
    const val VERSAO_FORMATO = 1

    /**
     * Versão mais nova que este app lê, e a do arquivo de sincronização. A 2 trouxe dados comprimidos. A 3 impede que
     * versões antigas do app, que deixavam a exclusão sempre vencer, gravem no mesmo arquivo. A 4 traz forma de
     * transação, parcelas e cartão de crédito, que um app antigo perderia ao regravar. A 5 traz os nomes das faixas da
     * regra 50/30/20 (spec 008), pelo mesmo motivo. A 6 traz o prazo das repetições (spec 014): um app antigo, ao
     * regravar, faria uma repetição de 6 meses voltar a repetir sem fim. A 7 traz o id das séries de repetição (spec 021):
     * um app antigo, ao regravar, soltaria os meses futuros da série.
     */
    const val VERSAO_FORMATO_MAXIMA = 7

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
