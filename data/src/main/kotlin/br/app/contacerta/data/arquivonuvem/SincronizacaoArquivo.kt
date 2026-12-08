package br.app.contacerta.data.arquivonuvem

import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ChaveBackup
import br.app.contacerta.data.backup.RestaurarBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.spec.SecretKeySpec

/** Resultado de criar ou atualizar o arquivo de sincronização. */
sealed interface ResultadoArquivo {
    /** Gravado e conferido. */
    data class Ok(
        val vinculo: VinculoNuvem,
    ) : ResultadoArquivo

    /** O serviço não mantém o acesso ao arquivo: escolher outro. */
    data object AcessoNaoMantido : ResultadoArquivo

    /** Não foi possível gravar ou conferir o arquivo. */
    data object Falha : ResultadoArquivo
}

/**
 * Arquivo de sincronização na nuvem da própria pessoa (spec 002). Nesta fatia, cria o arquivo e o atualiza a
 * pedido; ler o arquivo em outro aparelho e juntar alterações vêm nas próximas. O formato é o do backup
 * `.contacerta` com senha, então o arquivo também pode ser aberto em "Restaurar backup".
 */
class SincronizacaoArquivo(
    private val writer: BackupWriter,
    private val restaurar: RestaurarBackup,
    private val remoto: ArquivoRemoto,
    private val vinculos: VinculoRepository,
    private val agora: () -> Long = System::currentTimeMillis,
    private val iteracoes: Int = BackupCripto.ITERACOES,
) {
    private val mutex = Mutex()

    /** Vínculo atual, ou `null` com a sincronização desligada. */
    suspend fun vinculo(): VinculoNuvem? = vinculos.obter()

    /** Grava todos os dados, cifrados com [senha], no documento [uri] recém-criado e passa a usá-lo. */
    suspend fun criar(
        uri: String,
        senha: String,
    ): ResultadoArquivo =
        mutex.withLock {
            executar {
                remoto.manterAcesso(uri)
                try {
                    val chave = withContext(Dispatchers.Default) { BackupCripto.novaChave(senha.toCharArray(), iteracoes) }
                    gravarEConferir(uri, chave)
                    val descricao = remoto.descrever(uri)
                    val b64 = Base64.getEncoder()
                    VinculoNuvem(
                        uri = uri,
                        nomeArquivo = descricao.nome,
                        servico = descricao.servico,
                        chaveB64 = b64.encodeToString(chave.chave.encoded),
                        saltB64 = b64.encodeToString(chave.salt),
                        iteracoes = chave.iteracoes,
                        ultimaGravacao = agora(),
                    ).also { vinculos.salvar(it) }
                } catch (e: IOException) {
                    remoto.soltarAcesso(uri)
                    throw e
                }
            }
        }

    /** Grava de novo todos os dados no arquivo já ligado. */
    suspend fun atualizar(): ResultadoArquivo =
        mutex.withLock {
            val atual = vinculos.obter() ?: return@withLock ResultadoArquivo.Falha
            executar {
                val b64 = Base64.getDecoder()
                val chave = ChaveBackup(SecretKeySpec(b64.decode(atual.chaveB64), "AES"), b64.decode(atual.saltB64), atual.iteracoes)
                gravarEConferir(atual.uri, chave)
                atual.copy(ultimaGravacao = agora()).also { vinculos.salvar(it) }
            }
        }

    /** Desliga a sincronização neste aparelho; os dados e o arquivo na nuvem são mantidos. */
    suspend fun desligar() =
        mutex.withLock {
            vinculos.obter()?.let { remoto.soltarAcesso(it.uri) }
            vinculos.apagar()
        }

    /** Grava e lê de volta: só vale se o que está no arquivo puder ser decifrado e estiver íntegro (FR-003). */
    private suspend fun gravarEConferir(
        uri: String,
        chave: ChaveBackup,
    ) {
        remoto.gravar(uri, writer.gerarSincronizacao(chave))
        val lido = remoto.ler(uri)
        withContext(Dispatchers.Default) { restaurar.lerComChave(lido.inputStream(), chave.chave) }
    }

    private suspend fun executar(bloco: suspend () -> VinculoNuvem): ResultadoArquivo =
        try {
            ResultadoArquivo.Ok(bloco())
        } catch (e: AcessoNaoMantidoException) {
            Timber.w(e, "Arquivo de sincronização: acesso não mantido")
            ResultadoArquivo.AcessoNaoMantido
        } catch (e: IOException) {
            Timber.w(e, "Arquivo de sincronização: falha")
            ResultadoArquivo.Falha
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Arquivo de sincronização: conteúdo não confere")
            ResultadoArquivo.Falha
        }
}
