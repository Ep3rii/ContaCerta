package br.app.contacerta.data.arquivonuvem

import android.content.Context
import br.app.contacerta.data.security.CifraKeystore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Ligação deste aparelho com o arquivo de sincronização (spec 002). Guarda a chave derivada da senha, nunca a
 * senha, para gravar sem pedi-la de novo. [chaveB64], [saltB64] e [iteracoes] valem para o arquivo inteiro.
 */
@Serializable
data class VinculoNuvem(
    val uri: String,
    val nomeArquivo: String,
    /** Nome do serviço (ex.: "Google Drive"), ou vazio se não for conhecido. */
    val servico: String,
    val chaveB64: String,
    val saltB64: String,
    val iteracoes: Int,
    /** Última gravação confirmada (epoch ms). */
    val ultimaGravacao: Long,
)

/** Onde o [VinculoNuvem] fica guardado; os testes usam uma versão em memória. */
interface VinculoRepository {
    /** Vínculo atual, ou `null` com a sincronização desligada. */
    suspend fun obter(): VinculoNuvem?

    /** Grava ou substitui o vínculo. */
    suspend fun salvar(vinculo: VinculoNuvem)

    /** Remove o vínculo deste aparelho; o arquivo na nuvem não é alterado. */
    suspend fun apagar()
}

/** [VinculoRepository] num arquivo cifrado pelo Android Keystore, fora do backup do Android (FR-006). */
class VinculoCifrado(
    context: Context,
) : VinculoRepository {
    private val arquivo = File(context.noBackupFilesDir, "vinculo.bin")
    private val cifra = CifraKeystore("contacerta_vinculo")
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun obter(): VinculoNuvem? =
        withContext(Dispatchers.IO) {
            if (!arquivo.exists()) return@withContext null
            try {
                json.decodeFromString(VinculoNuvem.serializer(), cifra.decifrar(arquivo.readBytes()).decodeToString())
            } catch (e: GeneralSecurityException) {
                ilegivel(e)
            } catch (e: IOException) {
                ilegivel(e)
            } catch (e: IllegalArgumentException) {
                ilegivel(e)
            }
        }

    private fun ilegivel(e: Exception): VinculoNuvem? {
        Timber.w(e, "Vínculo de sincronização ilegível")
        return null
    }

    override suspend fun salvar(vinculo: VinculoNuvem) =
        withContext(Dispatchers.IO) {
            arquivo.writeBytes(cifra.cifrar(json.encodeToString(VinculoNuvem.serializer(), vinculo).encodeToByteArray()))
        }

    override suspend fun apagar() {
        withContext(Dispatchers.IO) { arquivo.delete() }
    }
}
