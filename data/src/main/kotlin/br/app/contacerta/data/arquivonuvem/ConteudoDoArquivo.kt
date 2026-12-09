package br.app.contacerta.data.arquivonuvem

import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.BackupInvalidoException
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ChaveBackup
import br.app.contacerta.data.backup.ConteudoBackup
import br.app.contacerta.data.backup.FormatoBackup
import br.app.contacerta.data.backup.MotivoBackupInvalido
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.backup.SenhaIncorretaException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Lê, confere e grava o conteúdo cifrado do arquivo de sincronização. */
internal class ConteudoDoArquivo(
    private val writer: BackupWriter,
    private val restaurar: RestaurarBackup,
    private val remoto: ArquivoRemoto,
) {
    /** Conteúdo e chave de um arquivo ainda não ligado, a partir da [senha]. */
    suspend fun abrirComSenha(
        bytes: ByteArray,
        senha: String,
    ): Pair<ConteudoBackup, ChaveBackup> = withContext(Dispatchers.Default) { abrir(bytes, senha) }

    /** Conteúdo do arquivo já ligado. */
    suspend fun abrirComChave(
        bytes: ByteArray,
        chave: ChaveBackup,
    ): ConteudoBackup = withContext(Dispatchers.Default) { restaurar.lerComChave(bytes.inputStream(), chave.chave).conteudo }

    /** `true` se o arquivo foi gravado por uma versão antiga do app e precisa passar para o formato atual. */
    fun formatoAntigo(bytes: ByteArray): Boolean =
        restaurar.lerManifesto(bytes.inputStream()).versaoFormato < FormatoBackup.VERSAO_FORMATO_MAXIMA

    /** Grava e lê de volta: só vale se o que está no arquivo puder ser decifrado e estiver íntegro (FR-003). */
    suspend fun gravarEConferir(
        uri: String,
        chave: ChaveBackup,
    ) {
        val dados = writer.gerarSincronizacao(chave)
        conferirConteudo(dados, chave) // nunca grava algo que não abriria
        remoto.gravar(uri, dados)
        conferirConteudo(remoto.ler(uri), chave)
    }

    /** Aqui, conteúdo inválido é falha de gravação, e não um arquivo desconhecido escolhido pela pessoa. */
    private suspend fun conferirConteudo(
        dados: ByteArray,
        chave: ChaveBackup,
    ) = withContext(Dispatchers.Default) {
        try {
            restaurar.lerComChave(dados.inputStream(), chave.chave)
        } catch (e: BackupInvalidoException) {
            throw IOException("O arquivo lido depois da gravação não abre: esperado o mesmo conteúdo gravado", e)
        } catch (e: SenhaIncorretaException) {
            throw IOException("O arquivo lido depois da gravação não abre: esperado o mesmo conteúdo gravado", e)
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
            throw BackupInvalidoException(
                MotivoBackupInvalido.NAO_E_BACKUP,
                detalhe = "cifrado=${manifesto.cifrado} compressao=${manifesto.compressao}; esperado cifrado=true compressao=gzip",
            )
        }
        val chave = BackupCripto.chaveDe(senha.toCharArray(), restaurar.parametros(manifesto))
        return restaurar.lerComChave(bytes.inputStream(), chave.chave).conteudo to chave
    }
}
