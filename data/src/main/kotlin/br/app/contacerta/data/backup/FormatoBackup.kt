package br.app.contacerta.data.backup

import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

/** Parâmetros do PBKDF2 no manifesto. */
@Serializable
data class KdfManifesto(
    val algoritmo: String,
    val iteracoes: Int,
    @SerialName("salt_b64") val saltB64: String,
)

/** Parâmetros do AES-GCM no manifesto. */
@Serializable
data class CifraManifesto(
    val algoritmo: String,
    @SerialName("nonce_b64") val nonceB64: String,
    @SerialName("tag_bits") val tagBits: Int,
)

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

/** Todas as tabelas sincronizáveis, com tombstones. */
data class ConteudoBackup(
    val grupos: List<GrupoEntity>,
    val contas: List<ContaEntity>,
    val categorias: List<CategoriaEntity>,
    val subcategorias: List<SubcategoriaEntity>,
    val lancamentos: List<LancamentoEntity>,
    val config: ConfigUsuarioEntity?,
) {
    /** Quantidade de registros ativos por tabela (vai para o manifesto). */
    fun contagens(): Map<String, Int> =
        mapOf(
            "contas" to contas.count { it.deletedAt == null },
            "grupos" to grupos.count { it.deletedAt == null },
            "categorias" to categorias.count { it.deletedAt == null },
            "subcategorias" to subcategorias.count { it.deletedAt == null },
            "lancamentos" to lancamentos.count { it.deletedAt == null },
        )
}

/** Por que um arquivo não pode ser restaurado. */
enum class MotivoBackupInvalido {
    /** Não é um backup do ContaCerta (ZIP sem manifesto ou outro formato). */
    NAO_E_BACKUP,

    /** Gerado por uma versão mais nova do app. */
    VERSAO_NOVA,

    /** Conteúdo corrompido ou inconsistente (referências, valores, pares de transferência). */
    CONTEUDO_INVALIDO,
}

/** O arquivo não pode ser restaurado por [motivo]; nada foi alterado. */
class BackupInvalidoException(
    val motivo: MotivoBackupInvalido,
    causa: Throwable? = null,
) : IOException("Backup inválido: $motivo", causa)

/** O backup é protegido e a senha não foi informada. */
class SenhaNecessariaException : IOException("Backup protegido por senha")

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
