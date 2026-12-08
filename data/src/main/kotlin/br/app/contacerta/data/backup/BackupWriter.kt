package br.app.contacerta.data.backup

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.sync.CodecSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Gera o backup completo `.contacerta` (FR-025, contracts/backup-format.md): ZIP com `manifest.json` aberto e
 * `data.json` (sem senha) ou `data.bin` (cifrado com [BackupCripto]). Os registros usam os mesmos campos da
 * nuvem (instantes ISO-8601 UTC, datas `aaaa-mm-dd`, valores em centavos) e incluem os tombstones.
 */
class BackupWriter(
    private val db: ContaCertaDatabase,
    private val appVersao: String,
    private val agora: () -> Long = System::currentTimeMillis,
    private val zona: ZoneId = ZoneId.systemDefault(),
    private val iteracoes: Int = BackupCripto.ITERACOES,
) {
    /** Lê o banco inteiro, numa transação (retrato consistente). */
    suspend fun conteudo(): ConteudoBackup =
        db.withTransaction {
            val dao = db.backupDao()
            ConteudoBackup(dao.grupos(), dao.contas(), dao.categorias(), dao.subcategorias(), dao.lancamentos(), dao.config())
        }

    /** Grava o backup em [saida]; com [senha] o conteúdo é cifrado. Retorna o manifesto gravado. */
    suspend fun gerar(
        saida: OutputStream,
        senha: CharArray?,
    ): Manifesto {
        require(senha == null || senha.size >= BackupCripto.SENHA_MINIMA) {
            "Senha com ${senha?.size} caracteres: esperado no mínimo ${BackupCripto.SENHA_MINIMA}"
        }
        val conteudo = conteudo()
        val dados = codificar(conteudo)
        val cifrado = senha?.let { BackupCripto.cifrar(dados, it, iteracoes) }
        val manifesto = manifesto(cifrado?.second).copy(contagens = conteudo.contagens())
        escrever(saida, manifesto, cifrado?.first ?: dados)
        return manifesto
    }

    /**
     * Conteúdo do arquivo de sincronização (spec 002): todos os dados, comprimidos e cifrados com [chave]. O
     * manifesto, que fica aberto, não leva nem as contagens.
     */
    suspend fun gerarSincronizacao(chave: ChaveBackup): ByteArray {
        val conteudo = conteudo()
        return withContext(Dispatchers.Default) {
            val comprimido = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(codificar(conteudo)) } }.toByteArray()
            val (corpo, parametros) = BackupCripto.cifrar(comprimido, chave)
            val manifesto =
                manifesto(parametros).copy(versaoFormato = FormatoBackup.VERSAO_FORMATO_MAXIMA, compressao = FormatoBackup.GZIP)
            ByteArrayOutputStream().also { escrever(it, manifesto, corpo) }.toByteArray()
        }
    }

    private fun codificar(c: ConteudoBackup): ByteArray =
        FormatoBackup.json.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), json(c)).toByteArray()

    private fun manifesto(parametros: ParametrosCifra?): Manifesto {
        val base64 = Base64.getEncoder()
        return Manifesto(
            geradoEm = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(agora()).atZone(zona)),
            appVersao = appVersao,
            cifrado = parametros != null,
            kdf = parametros?.let { KdfManifesto(BackupCripto.KDF_NOME, it.iteracoes, base64.encodeToString(it.salt)) },
            cifra = parametros?.let { CifraManifesto(BackupCripto.CIFRA_NOME, base64.encodeToString(it.nonce), TAG_BITS) },
        )
    }

    private fun escrever(
        saida: OutputStream,
        manifesto: Manifesto,
        corpo: ByteArray,
    ) {
        ZipOutputStream(saida).use { zip ->
            zip.putNextEntry(ZipEntry(FormatoBackup.MANIFESTO))
            zip.write(FormatoBackup.json.encodeToString(Manifesto.serializer(), manifesto).toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(if (manifesto.cifrado) FormatoBackup.DADOS_CIFRADOS else FormatoBackup.DADOS_ABERTOS))
            zip.write(corpo)
            zip.closeEntry()
        }
    }

    private fun json(c: ConteudoBackup) =
        buildJsonObject {
            put("grupos", JsonArray(c.grupos.map(CodecSync::json)))
            put("contas", JsonArray(c.contas.map(CodecSync::json)))
            put("categorias", JsonArray(c.categorias.map(CodecSync::json)))
            put("subcategorias", JsonArray(c.subcategorias.map(CodecSync::json)))
            put("lancamentos", JsonArray(c.lancamentos.map(CodecSync::json)))
            put("config_usuario", c.config?.let(CodecSync::json) ?: JsonNull)
        }

    private companion object {
        const val TAG_BITS = 128
    }
}
