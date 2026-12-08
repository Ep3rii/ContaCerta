package br.app.contacerta.data.backup

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.sync.CodecSync
import br.app.contacerta.data.util.MetadadosEscrita
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.IOException
import java.io.InputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import javax.crypto.SecretKey

/** Como aplicar um backup quando o app já tem dados (FR-025a). */
enum class ModoRestauracao {
    /** O banco passa a ser igual ao backup; o que não está nele vira exclusão sincronizável. */
    SUBSTITUIR,

    /** Acrescenta lançamentos ausentes (sem duplicados) e mescla cadastros pelo nome (U1). */
    MESCLAR,
}

/** Backup lido e validado, pronto para aplicar. */
data class BackupLido(
    val manifesto: Manifesto,
    val conteudo: ConteudoBackup,
)

/** Resultado da restauração. */
data class ResultadoRestauracao(
    val lancamentosGravados: Int,
    val lancamentosIgnorados: Int,
)

/**
 * Restauração do backup `.contacerta` (contracts/backup-format.md):
 * 1. [lerManifesto] e [ler] validam formato, versão, senha e todo o conteúdo antes de gravar qualquer coisa;
 * 2. [aplicar] grava numa única transação, como alterações deste aparelho (`dirty`, novo `updated_at`), para
 *    que a sincronização leve o resultado aos outros aparelhos. Qualquer erro desfaz tudo.
 */
class RestaurarBackup(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) {
    /** Lê só o manifesto (para saber se pede senha). @throws BackupInvalidoException */
    fun lerManifesto(entrada: InputStream): Manifesto = manifesto(entradas(entrada))

    /** Lê, decifra (se preciso) e valida. @throws SenhaNecessariaException, SenhaIncorretaException, BackupInvalidoException */
    fun ler(
        entrada: InputStream,
        senha: CharArray?,
    ): BackupLido = ler(entrada) { dados, p -> BackupCripto.decifrar(dados, senha ?: throw SenhaNecessariaException(), p) }

    /** Como [ler], com a chave já derivada (arquivo de sincronização). @throws SenhaIncorretaException, BackupInvalidoException */
    fun lerComChave(
        entrada: InputStream,
        chave: SecretKey,
    ): BackupLido = ler(entrada) { dados, p -> BackupCripto.decifrar(dados, chave, p) }

    private fun ler(
        entrada: InputStream,
        decifrar: (ByteArray, ParametrosCifra) -> ByteArray,
    ): BackupLido {
        val arquivos = entradas(entrada)
        val manifesto = manifesto(arquivos)
        val bruto =
            if (manifesto.cifrado) {
                decifrar(arquivos[FormatoBackup.DADOS_CIFRADOS] ?: invalido(), parametros(manifesto))
            } else {
                arquivos[FormatoBackup.DADOS_ABERTOS] ?: invalido()
            }
        val conteudo = interpretar(bruto, manifesto)
        validar(conteudo)
        return BackupLido(manifesto, conteudo)
    }

    private fun interpretar(
        bruto: ByteArray,
        manifesto: Manifesto,
    ): ConteudoBackup =
        try {
            decodificar(FormatoBackup.json.parseToJsonElement(descomprimir(bruto, manifesto).decodeToString()).jsonObject)
        } catch (e: SerializationException) {
            invalido(e)
        } catch (e: IllegalArgumentException) {
            invalido(e)
        } catch (e: ZipException) {
            invalido(e)
        }

    private fun descomprimir(
        bruto: ByteArray,
        manifesto: Manifesto,
    ): ByteArray {
        if (manifesto.compressao != FormatoBackup.GZIP) return bruto
        return GZIPInputStream(bruto.inputStream()).use { it.readBytes() }
    }

    /** `true` se o app já tem dados (a tela pergunta substituir ou mesclar). */
    suspend fun temDados(): Boolean = db.backupDao().temDados()

    /** Grava o backup no banco, numa transação. */
    suspend fun aplicar(
        backup: ConteudoBackup,
        modo: ModoRestauracao,
    ): ResultadoRestauracao {
        val agora = meta.agora()
        val aparelho = meta.deviceId()
        return db.withTransaction {
            when (modo) {
                ModoRestauracao.SUBSTITUIR -> substituir(backup, agora, aparelho)
                ModoRestauracao.MESCLAR -> MesclaBackup(db.backupDao(), agora, aparelho).mesclar(backup)
            }
        }
    }

    private suspend fun substituir(
        b: ConteudoBackup,
        agora: Long,
        aparelho: String,
    ): ResultadoRestauracao {
        val dao = db.backupDao()

        fun ausente(
            id: String,
            ids: Set<String>,
            excluido: Long?,
        ) = excluido == null && id !in ids
        val idsG = b.grupos.map { it.id }.toSet()
        val idsC = b.contas.map { it.id }.toSet()
        val idsCat = b.categorias.map { it.id }.toSet()
        val idsSub = b.subcategorias.map { it.id }.toSet()
        val idsL = b.lancamentos.map { it.id }.toSet()
        dao.gravarLancamentos(
            dao.lancamentos().filter { ausente(it.id, idsL, it.deletedAt) }.map {
                it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
            } + b.lancamentos.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null) },
        )
        dao.gravarSubcategorias(
            dao.subcategorias().filter { ausente(it.id, idsSub, it.deletedAt) }.map {
                it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
            } + b.subcategorias.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null) },
        )
        dao.gravarCategorias(
            dao.categorias().filter { ausente(it.id, idsCat, it.deletedAt) }.map {
                it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
            } + b.categorias.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null) },
        )
        dao.gravarContas(
            dao.contas().filter { ausente(it.id, idsC, it.deletedAt) }.map {
                it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
            } + b.contas.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null) },
        )
        dao.gravarGrupos(
            dao.grupos().filter { ausente(it.id, idsG, it.deletedAt) }.map {
                it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
            } + b.grupos.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null) },
        )
        b.config?.let { dao.gravarConfig(it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null)) }
        return ResultadoRestauracao(b.lancamentos.count { it.deletedAt == null }, 0)
    }

    // ------------------------------------------------------------------ leitura

    private fun entradas(entrada: InputStream): Map<String, ByteArray> =
        try {
            ZipInputStream(entrada).use(::lerZip)
        } catch (e: ZipException) {
            throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP, e)
        } catch (e: IOException) {
            throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP, e)
        }

    private fun lerZip(zip: ZipInputStream): Map<String, ByteArray> {
        val mapa = mutableMapOf<String, ByteArray>()
        generateSequence { zip.nextEntry }.filter { it.name in NOMES }.forEach { mapa[it.name] = zip.readBytes() }
        return mapa
    }

    private fun decodificarManifesto(bytes: ByteArray?): Manifesto =
        try {
            FormatoBackup.json.decodeFromString(Manifesto.serializer(), requireNotNull(bytes) { "sem manifesto" }.decodeToString())
        } catch (e: SerializationException) {
            throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP, e)
        } catch (e: IllegalArgumentException) {
            throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP, e)
        }

    private fun manifesto(arquivos: Map<String, ByteArray>): Manifesto {
        val m = decodificarManifesto(arquivos[FormatoBackup.MANIFESTO])
        return when {
            m.formato != FormatoBackup.FORMATO -> throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP)
            m.versaoFormato > FormatoBackup.VERSAO_FORMATO_MAXIMA || m.versaoEsquema > FormatoBackup.VERSAO_ESQUEMA ->
                throw BackupInvalidoException(MotivoBackupInvalido.VERSAO_NOVA)
            else -> m
        }
    }

    /** Parâmetros públicos da cifra de um backup protegido. @throws BackupInvalidoException se faltarem ou forem absurdos. */
    fun parametros(m: Manifesto): ParametrosCifra {
        val kdf = m.kdf ?: invalido()
        val cifra = m.cifra ?: invalido()
        // Um arquivo adulterado poderia pedir bilhões de iterações e travar o app.
        if (kdf.iteracoes !in 1..ITERACOES_MAXIMAS) invalido()
        val b64 = Base64.getDecoder()
        return try {
            ParametrosCifra(b64.decode(kdf.saltB64), b64.decode(cifra.nonceB64), kdf.iteracoes)
        } catch (e: IllegalArgumentException) {
            invalido(e)
        }
    }

    private fun decodificar(j: JsonObject): ConteudoBackup {
        fun lista(nome: String): List<JsonObject> = (j[nome] ?: invalido()).jsonArray.map { comRevision(it) }
        return ConteudoBackup(
            grupos = lista("grupos").map(CodecSync::grupo),
            contas = lista("contas").map(CodecSync::conta),
            categorias = lista("categorias").map(CodecSync::categoria),
            subcategorias = lista("subcategorias").map(CodecSync::subcategoria),
            lancamentos = lista("lancamentos").map(CodecSync::lancamento),
            config = (j["config_usuario"] as? JsonObject)?.let { CodecSync.config(comRevision(it)) },
        )
    }

    // O codec da nuvem exige `revision`; no backup ela não existe (os registros voltam como pendentes).
    private fun comRevision(e: JsonElement): JsonObject = JsonObject(e.jsonObject + ("revision" to JsonPrimitive(0)))

    /** Confere ids únicos, referências, valores e pares de transferência. Nada é gravado se falhar. */
    private fun validar(c: ConteudoBackup) {
        val grupos = c.grupos.map { it.id }
        val contas = c.contas.map { it.id }
        val categorias = c.categorias.map { it.id }
        val subcategorias = c.subcategorias.map { it.id }
        val todos = listOf(grupos, contas, categorias, subcategorias, c.lancamentos.map { it.id })
        val g = grupos.toSet()
        val ct = contas.toSet()
        val cat = categorias.toSet()
        val sub = subcategorias.toSet()
        val ativos = c.lancamentos.filter { it.deletedAt == null }
        val ok =
            todos.all { it.size == it.toSet().size } &&
                c.categorias.all { it.grupoPadraoId == null || it.grupoPadraoId in g } &&
                c.subcategorias.all { it.categoriaId in cat } &&
                ativos.all { l -> referenciasOk(l, ct, cat, sub, g) } &&
                ativos.filter { it.transferenciaId != null }.groupBy { it.transferenciaId }.values.all { it.size == 2 }
        if (!ok) invalido()
    }

    private fun referenciasOk(
        l: LancamentoEntity,
        contas: Set<String>,
        categorias: Set<String>,
        subcategorias: Set<String>,
        grupos: Set<String>,
    ) = l.contaId in contas &&
        (l.contaVinculadaId == null || l.contaVinculadaId in contas) &&
        l.categoriaId in categorias &&
        (l.subcategoriaId == null || l.subcategoriaId in subcategorias) &&
        l.grupoId in grupos &&
        listOf(l.entrada, l.saida, l.transfEntrada, l.transfSaida).all { it >= 0 }

    private fun invalido(causa: Throwable? = null): Nothing = throw BackupInvalidoException(MotivoBackupInvalido.CONTEUDO_INVALIDO, causa)

    private companion object {
        const val ITERACOES_MAXIMAS = 10_000_000
        val NOMES = setOf(FormatoBackup.MANIFESTO, FormatoBackup.DADOS_ABERTOS, FormatoBackup.DADOS_CIFRADOS)
    }
}
