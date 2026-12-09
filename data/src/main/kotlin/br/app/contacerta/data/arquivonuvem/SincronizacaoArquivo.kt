package br.app.contacerta.data.arquivonuvem

import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.BackupInvalidoException
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ChaveBackup
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.backup.SenhaIncorretaException
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.log.RegistroDeEventos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Arquivo de sincronização na nuvem da própria pessoa (spec 002). O formato é o do backup `.contacerta` com senha, então
 * ele também abre em "Restaurar backup".
 *
 * Toda gravação segue a ordem ler → juntar no banco → gravar, e só acontece se este aparelho tiver algo que o arquivo não
 * tem: sem isso, dois aparelhos abertos regravariam o arquivo um para o outro sem parar. O banco é confirmado antes da
 * gravação: se ela falhar no meio e estragar o arquivo, este aparelho já tem tudo. Um arquivo que não pôde ser lido nunca
 * é sobrescrito (FR-014).
 */
@Suppress("TooManyFunctions") // Uma função por ação da pessoa, sob o mesmo bloqueio.
class SincronizacaoArquivo(
    db: ContaCertaDatabase,
    meta: MetadadosEscrita,
    writer: BackupWriter,
    restaurar: RestaurarBackup,
    private val remoto: ArquivoRemoto,
    private val vinculos: VinculoRepository,
    private val agora: () -> Long = System::currentTimeMillis,
    private val iteracoes: Int = BackupCripto.ITERACOES,
) {
    private val juncao = JuncaoDeDados(db, meta)
    private val conteudoDoArquivo = ConteudoDoArquivo(writer, restaurar, remoto)
    private val mutex = Mutex()
    private val _emAndamento = MutableStateFlow(false)

    /** `true` enquanto o arquivo é lido ou gravado. */
    val emAndamento: StateFlow<Boolean> = _emAndamento.asStateFlow()

    /** Vínculo atual e cada mudança dele; `null` com a sincronização desligada. */
    val vinculoAtual: Flow<VinculoNuvem?> = vinculos.observar()

    /** `true` se há alterações deste aparelho que ainda não foram para o arquivo. */
    val temAlteracoes: Flow<Boolean> = db.syncDao().observarPendentes().map { it > 0 }.distinctUntilChanged()

    /** Vínculo atual, ou `null` com a sincronização desligada. */
    suspend fun vinculo(): VinculoNuvem? = vinculos.obter()

    /** Grava todos os dados, cifrados com [senha], no documento [uri] recém-criado e passa a usá-lo. */
    suspend fun criar(
        uri: String,
        senha: String,
    ): ResultadoArquivo =
        exclusivo {
            val anterior = vinculos.obter()
            executar {
                remoto.manterAcesso(uri)
                try {
                    val chave = withContext(Dispatchers.Default) { BackupCripto.novaChave(senha.toCharArray(), iteracoes) }
                    conteudoDoArquivo.gravarEConferir(uri, chave)
                    trocarVinculo(anterior, sincronizado(novoVinculo(uri, chave)))
                } catch (e: IOException) {
                    soltarSeNovo(uri, anterior)
                    throw e
                }
            }
        }

    /**
     * Liga este aparelho ao arquivo [uri], já usado em outro: junta os dados dos dois lados e grava o resultado. Serve
     * também para digitar a senha nova do arquivo atual. Com a senha errada ou um arquivo desconhecido, nada muda.
     */
    suspend fun ligar(
        uri: String,
        senha: String,
    ): ResultadoArquivo =
        exclusivo {
            val anterior = vinculos.obter()
            var ligado: VinculoNuvem? = null
            executar({ ligado }) {
                val bytes = remoto.ler(uri)
                val (conteudo, chave) = conteudoDoArquivo.abrirComSenha(bytes, senha)
                remoto.manterAcesso(uri)
                val (vinculo, faltaGravar) =
                    try {
                        val novo = novoVinculo(uri, chave)
                        val falta = juncao.juntarAoLigar(conteudo) || conteudoDoArquivo.formatoAntigo(bytes)
                        trocarVinculo(anterior, novo.copy(gravacaoPendente = falta)) to falta
                    } catch (e: IOException) {
                        soltarSeNovo(uri, anterior)
                        throw e
                    }
                ligado = vinculo
                if (faltaGravar) conteudoDoArquivo.gravarEConferir(uri, chave)
                sincronizado(vinculo).also { vinculos.salvar(it) }
            }
        }

    /** Junta o que houver de novo no arquivo e grava o que só este aparelho tem. */
    suspend fun atualizar(decisao: DecisaoExclusao = DecisaoExclusao.PERGUNTAR): ResultadoArquivo =
        exclusivo { atualizarSemEsperar(decisao) }

    /** Como [atualizar], mas não baixa o arquivo se nada mudou nele nem neste aparelho. */
    suspend fun conferir(): ResultadoArquivo =
        mutex.withLock {
            val atual = vinculos.obter() ?: return@withLock ResultadoArquivo.Falha
            if (nadaMudou(atual)) return@withLock ResultadoArquivo.Ok(registrarConferencia(atual))
            marcandoAndamento { atualizarSemEsperar(DecisaoExclusao.PERGUNTAR) }
        }

    /** Passa a proteger o arquivo com a senha [nova]. Os outros aparelhos pedem essa senha na próxima sincronização. */
    suspend fun trocarSenha(nova: String): ResultadoArquivo =
        exclusivo {
            atualizarSemEsperar(DecisaoExclusao.PERGUNTAR) {
                withContext(Dispatchers.Default) { BackupCripto.novaChave(nova.toCharArray(), iteracoes) }
            }
        }

    /** Desliga neste aparelho, mantendo os dados e o arquivo. */
    suspend fun desligar(): Unit =
        mutex.withLock {
            vinculos.obter()?.let { remoto.soltarAcesso(it.uri) }
            vinculos.apagar()
        }

    /** Apaga o arquivo do serviço e desliga. Se o serviço não apagar, nada muda e o resultado é `false`. */
    suspend fun apagarArquivo(): Boolean =
        mutex.withLock {
            val atual = vinculos.obter() ?: return@withLock false
            try {
                remoto.apagar(atual.uri)
            } catch (e: IOException) {
                RegistroDeEventos.aviso("arquivo_sincronizacao_nao_apagado", e)
                return@withLock false
            }
            remoto.soltarAcesso(atual.uri)
            vinculos.apagar()
            true
        }

    /** [novaChave] troca a senha do arquivo e obriga a gravá-lo. */
    private suspend fun atualizarSemEsperar(
        decisao: DecisaoExclusao,
        novaChave: (suspend () -> ChaveBackup)? = null,
    ): ResultadoArquivo {
        val atual = vinculos.obter() ?: return ResultadoArquivo.Falha
        var juntado: VinculoNuvem? = null
        val resultado =
            executar({ juntado }) {
                val versaoLida = versaoOuNulo(atual.uri)
                val bytes = remoto.ler(atual.uri)
                val faltaGravar =
                    juncao.juntar(conteudoDoArquivo.abrirComChave(bytes, atual.chave()), decisao) || conteudoDoArquivo.formatoAntigo(bytes)
                juntado = atual
                val novo = if (novaChave == null) atual else atual.com(novaChave())
                if (faltaGravar || novaChave != null) {
                    conteudoDoArquivo.gravarEConferir(novo.uri, novo.chave())
                    sincronizado(novo)
                } else {
                    novo.copy(
                        ultimaGravacao = agora(),
                        versaoConferida = versaoLida,
                        lidoEm = agora(),
                        gravacaoPendente = false,
                        erro = null,
                    )
                }.also { vinculos.salvar(it) }
            }
        return resultado.also { registrarErro(atual, it) }
    }

    private suspend fun registrarErro(
        atual: VinculoNuvem,
        resultado: ResultadoArquivo,
    ) {
        val erro = resultado.erroDoVinculo() ?: return
        vinculos.salvar(
            atual.copy(
                erro = erro,
                exclusoes = (resultado as? ResultadoArquivo.ExclusaoEmMassa)?.quantidade ?: 0,
                gravacaoPendente = atual.gravacaoPendente || resultado is ResultadoArquivo.GravacaoPendente,
            ),
        )
    }

    private suspend fun nadaMudou(atual: VinculoNuvem): Boolean =
        atual.versaoConferida != null &&
            atual.erro == null &&
            // Alguns serviços informam a data nova antes de baixar o conteúdo: de tempos em tempos, lê assim mesmo.
            agora() - atual.lidoEm < VALIDADE_DA_VERSAO_MS &&
            !atual.gravacaoPendente &&
            !temAlteracoes.first() &&
            versaoOuNulo(atual.uri) == atual.versaoConferida

    /** A data da última sincronização só é regravada de hora em hora, para não mexer no armazenamento a cada conferência. */
    private suspend fun registrarConferencia(atual: VinculoNuvem): VinculoNuvem {
        if (agora() - atual.ultimaGravacao < INTERVALO_REGISTRO_MS) return atual
        return atual.copy(ultimaGravacao = agora()).also { vinculos.salvar(it) }
    }

    /** Alguns serviços não informam a data do arquivo; nesse caso ele é sempre lido. */
    private suspend fun versaoOuNulo(uri: String): Long? =
        try {
            remoto.versao(uri)
        } catch (e: IOException) {
            RegistroDeEventos.informacao("arquivo_sincronizacao_sem_versao", e)
            null
        }

    private suspend fun sincronizado(v: VinculoNuvem): VinculoNuvem =
        v.copy(ultimaGravacao = agora(), versaoConferida = versaoOuNulo(v.uri), lidoEm = agora(), gravacaoPendente = false, erro = null)

    private suspend fun trocarVinculo(
        anterior: VinculoNuvem?,
        novo: VinculoNuvem,
    ): VinculoNuvem {
        vinculos.salvar(novo)
        if (anterior != null && anterior.uri != novo.uri) remoto.soltarAcesso(anterior.uri)
        return novo
    }

    private suspend fun soltarSeNovo(
        uri: String,
        anterior: VinculoNuvem?,
    ) {
        if (uri != anterior?.uri) remoto.soltarAcesso(uri)
    }

    private suspend fun exclusivo(bloco: suspend () -> ResultadoArquivo): ResultadoArquivo = mutex.withLock { marcandoAndamento(bloco) }

    private suspend fun marcandoAndamento(bloco: suspend () -> ResultadoArquivo): ResultadoArquivo {
        _emAndamento.value = true
        try {
            return bloco()
        } finally {
            _emAndamento.value = false
        }
    }

    private suspend fun novoVinculo(
        uri: String,
        chave: ChaveBackup,
    ): VinculoNuvem {
        val descricao = remoto.descrever(uri)
        return VinculoNuvem(uri, descricao.nome, descricao.servico, "", "", 0, ultimaGravacao = 0).com(chave)
    }

    /** Traduz as falhas; [aposJuntar] devolve o vínculo quando os dados já foram juntados e só a gravação falhou. */
    private suspend fun executar(
        aposJuntar: () -> VinculoNuvem? = { null },
        bloco: suspend () -> VinculoNuvem,
    ): ResultadoArquivo =
        try {
            ResultadoArquivo.Ok(bloco())
        } catch (e: AcessoNaoMantidoException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_acesso_nao_mantido", e)
            ResultadoArquivo.AcessoNaoMantido
        } catch (e: SenhaIncorretaException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_senha_nao_abre", e)
            ResultadoArquivo.SenhaIncorreta
        } catch (e: BackupInvalidoException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_nao_reconhecido", e)
            ResultadoArquivo.NaoReconhecido
        } catch (e: ExclusaoEmMassaException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_exclusao_em_massa", e)
            ResultadoArquivo.ExclusaoEmMassa(e.quantidade)
        } catch (e: ArquivoInacessivelException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_sem_acesso", e)
            aposJuntar()?.let { ResultadoArquivo.GravacaoPendente(it) } ?: ResultadoArquivo.SemAcesso
        } catch (e: IOException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_falha", e)
            aposJuntar()?.let { ResultadoArquivo.GravacaoPendente(it) } ?: ResultadoArquivo.Falha
        } catch (e: GeneralSecurityException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_falha_cifra", e)
            ResultadoArquivo.Falha
        }

    private companion object {
        const val VALIDADE_DA_VERSAO_MS = 5 * 60 * 1_000L
        const val INTERVALO_REGISTRO_MS = 60 * 60 * 1_000L
    }
}
