package br.app.contacerta.data.backup

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.sync.CodecSync
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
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
        require(senha == null || senha.size >= BackupCripto.SENHA_MINIMA) { "senha curta" }
        val conteudo = conteudo()
        val dados = FormatoBackup.json.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), json(conteudo)).toByteArray()
        val geradoEm = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(agora()).atZone(zona))
        val base64 = Base64.getEncoder()
        val (corpo, manifesto) =
            if (senha == null) {
                dados to Manifesto(geradoEm = geradoEm, appVersao = appVersao, cifrado = false, contagens = conteudo.contagens())
            } else {
                val (cifrado, p) = BackupCripto.cifrar(dados, senha, iteracoes)
                cifrado to
                    Manifesto(
                        geradoEm = geradoEm,
                        appVersao = appVersao,
                        cifrado = true,
                        kdf = KdfManifesto(BackupCripto.KDF_NOME, p.iteracoes, base64.encodeToString(p.salt)),
                        cifra = CifraManifesto(BackupCripto.CIFRA_NOME, base64.encodeToString(p.nonce), TAG_BITS),
                        contagens = conteudo.contagens(),
                    )
            }
        ZipOutputStream(saida).use { zip ->
            zip.putNextEntry(ZipEntry(FormatoBackup.MANIFESTO))
            zip.write(FormatoBackup.json.encodeToString(Manifesto.serializer(), manifesto).toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(if (senha == null) FormatoBackup.DADOS_ABERTOS else FormatoBackup.DADOS_CIFRADOS))
            zip.write(corpo)
            zip.closeEntry()
        }
        return manifesto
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
