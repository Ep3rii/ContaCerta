package br.app.contacerta.data.arquivonuvem

import androidx.room.withTransaction
import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.BackupInvalidoException
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ChaveBackup
import br.app.contacerta.data.backup.ConteudoBackup
import br.app.contacerta.data.backup.FormatoBackup
import br.app.contacerta.data.backup.MotivoBackupInvalido
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.backup.SenhaIncorretaException
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.sync.RemotoEmMemoria
import br.app.contacerta.data.sync.ResultadoSync
import br.app.contacerta.data.sync.SyncEngine
import br.app.contacerta.data.util.MetadadosEscrita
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

    /** A senha não abre o arquivo; nada mudou. */
    data object SenhaIncorreta : ResultadoArquivo

    /** O arquivo não é de sincronização do ContaCerta, está danificado ou é de uma versão mais nova; nada mudou. */
    data object NaoReconhecido : ResultadoArquivo

    /** Os dados do arquivo já estão no aparelho, mas não foi possível gravar o resultado de volta. */
    data class GravacaoPendente(
        val vinculo: VinculoNuvem,
    ) : ResultadoArquivo

    /** Não foi possível ler, gravar ou conferir o arquivo. */
    data object Falha : ResultadoArquivo
}

/**
 * Arquivo de sincronização na nuvem da própria pessoa (spec 002): criar, ligar a um existente e atualizar a
 * pedido. O formato é o do backup `.contacerta` com senha, então ele também abre em "Restaurar backup".
 *
 * Toda gravação segue a ordem ler → juntar no banco → gravar. O banco é confirmado antes da gravação: se ela
 * falhar no meio e estragar o arquivo, este aparelho já tem tudo. Um arquivo que não pôde ser lido nunca é
 * sobrescrito (FR-014).
 */
class SincronizacaoArquivo(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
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
                    novoVinculo(uri, chave, agora()).also { vinculos.salvar(it) }
                } catch (e: IOException) {
                    remoto.soltarAcesso(uri)
                    throw e
                }
            }
        }

    /**
     * Liga este aparelho ao arquivo [uri], já usado em outro: junta os dados dos dois lados e grava o resultado.
     * Com a senha errada ou um arquivo desconhecido, nada muda no aparelho nem no arquivo.
     */
    suspend fun ligar(
        uri: String,
        senha: String,
    ): ResultadoArquivo =
        mutex.withLock {
            var ligado: VinculoNuvem? = null
            executar({ ligado }) {
                val bytes = remoto.ler(uri)
                val (conteudo, chave) = withContext(Dispatchers.Default) { abrir(bytes, senha) }
                remoto.manterAcesso(uri)
                val vinculo =
                    try {
                        val novo = novoVinculo(uri, chave, ultimaGravacao = 0)
                        juntar(conteudo)
                        novo.also { vinculos.salvar(it) }
                    } catch (e: IOException) {
                        remoto.soltarAcesso(uri)
                        throw e
                    }
                ligado = vinculo
                gravarEConferir(uri, chave)
                vinculo.copy(ultimaGravacao = agora()).also { vinculos.salvar(it) }
            }
        }

    /** Junta o que houver de novo no arquivo e grava o resultado. */
    suspend fun atualizar(): ResultadoArquivo =
        mutex.withLock {
            val atual = vinculos.obter() ?: return@withLock ResultadoArquivo.Falha
            var juntou = false
            executar({ atual.takeIf { juntou } }) {
                val b64 = Base64.getDecoder()
                val chave = ChaveBackup(SecretKeySpec(b64.decode(atual.chaveB64), "AES"), b64.decode(atual.saltB64), atual.iteracoes)
                val bytes = remoto.ler(atual.uri)
                juntar(withContext(Dispatchers.Default) { restaurar.lerComChave(bytes.inputStream(), chave.chave).conteudo })
                juntou = true
                gravarEConferir(atual.uri, chave)
                atual.copy(ultimaGravacao = agora()).also { vinculos.salvar(it) }
            }
        }

    private fun abrir(
        bytes: ByteArray,
        senha: String,
    ): Pair<ConteudoBackup, ChaveBackup> {
        val manifesto = restaurar.lerManifesto(bytes.inputStream())
        // Um backup comum também abriria, mas seria sobrescrito: só aceita o arquivo de sincronização.
        if (!manifesto.cifrado ||
            manifesto.compressao != FormatoBackup.GZIP
        ) {
            throw BackupInvalidoException(MotivoBackupInvalido.NAO_E_BACKUP)
        }
        val chave = BackupCripto.chaveDe(senha.toCharArray(), restaurar.parametros(manifesto))
        return restaurar.lerComChave(bytes.inputStream(), chave.chave).conteudo to chave
    }

    /**
     * Junta [conteudo] ao banco com as regras de conflito do [SyncEngine], numa transação só (FR-013). Recebe
     * antes de enviar: sem isso, a versão antiga de um cadastro já renomeado em outro aparelho pareceria um
     * cadastro novo com nome repetido.
     */
    private suspend fun juntar(conteudo: ConteudoBackup) {
        db.withTransaction {
            db.syncDao().marcarTudoParaEnvio()
            db.syncDao().limparCursores()
            val motor = SyncEngine(db, RemotoEmMemoria(conteudo), meta)
            listOf(motor.sincronizar(apenasPull = true), motor.sincronizar()).forEach {
                if (it is ResultadoSync.Falha) throw IOException("Não foi possível juntar os dados: ${it.codigo}")
            }
        }
    }

    private suspend fun novoVinculo(
        uri: String,
        chave: ChaveBackup,
        ultimaGravacao: Long,
    ): VinculoNuvem {
        val descricao = remoto.descrever(uri)
        val b64 = Base64.getEncoder()
        return VinculoNuvem(
            uri = uri,
            nomeArquivo = descricao.nome,
            servico = descricao.servico,
            chaveB64 = b64.encodeToString(chave.chave.encoded),
            saltB64 = b64.encodeToString(chave.salt),
            iteracoes = chave.iteracoes,
            ultimaGravacao = ultimaGravacao,
        )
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
        val dados = writer.gerarSincronizacao(chave)
        conferir(dados, chave) // nunca grava algo que não abriria
        remoto.gravar(uri, dados)
        conferir(remoto.ler(uri), chave)
    }

    /** Aqui, conteúdo inválido é falha de gravação, e não um arquivo desconhecido escolhido pela pessoa. */
    private suspend fun conferir(
        dados: ByteArray,
        chave: ChaveBackup,
    ) = withContext(Dispatchers.Default) {
        try {
            restaurar.lerComChave(dados.inputStream(), chave.chave)
        } catch (e: BackupInvalidoException) {
            throw IOException("O arquivo gravado não confere", e)
        } catch (e: SenhaIncorretaException) {
            throw IOException("O arquivo gravado não confere", e)
        }
    }

    /** Traduz as falhas; [aposJuntar] devolve o vínculo quando os dados já foram juntados e só a gravação falhou. */
    private suspend fun executar(
        aposJuntar: () -> VinculoNuvem? = { null },
        bloco: suspend () -> VinculoNuvem,
    ): ResultadoArquivo =
        try {
            ResultadoArquivo.Ok(bloco())
        } catch (e: AcessoNaoMantidoException) {
            Timber.w(e, "Arquivo de sincronização: acesso não mantido")
            ResultadoArquivo.AcessoNaoMantido
        } catch (e: SenhaIncorretaException) {
            Timber.w(e, "Arquivo de sincronização: senha não abre")
            ResultadoArquivo.SenhaIncorreta
        } catch (e: BackupInvalidoException) {
            Timber.w(e, "Arquivo de sincronização: não reconhecido")
            ResultadoArquivo.NaoReconhecido
        } catch (e: IOException) {
            Timber.w(e, "Arquivo de sincronização: falha")
            aposJuntar()?.let { ResultadoArquivo.GravacaoPendente(it) } ?: ResultadoArquivo.Falha
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Arquivo de sincronização: falha na cifra")
            ResultadoArquivo.Falha
        }
}
