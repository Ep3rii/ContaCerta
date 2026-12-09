package br.app.contacerta.data.arquivonuvem

import android.content.Context
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.security.CifraKeystore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

/** [VinculoRepository] num arquivo cifrado pelo Android Keystore, fora do backup do Android (FR-006). */
class VinculoCifrado(
    context: Context,
) : VinculoRepository {
    private val arquivo = File(context.noBackupFilesDir, "vinculo.bin")
    private val cifra = CifraKeystore("contacerta_vinculo")
    private val json = Json { ignoreUnknownKeys = true }

    private val mudancas = MutableStateFlow(0)

    override fun observar(): Flow<VinculoNuvem?> = mudancas.map { obter() }.distinctUntilChanged()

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
        RegistroDeEventos.aviso("vinculo_sincronizacao_ilegivel", e)
        return null
    }

    override suspend fun salvar(vinculo: VinculoNuvem): Unit =
        withContext(Dispatchers.IO) {
            arquivo.writeBytes(cifra.cifrar(json.encodeToString(VinculoNuvem.serializer(), vinculo).encodeToByteArray()))
            mudancas.update { it + 1 }
        }

    override suspend fun apagar() {
        withContext(Dispatchers.IO) { arquivo.delete() }
        mudancas.update { it + 1 }
    }
}
