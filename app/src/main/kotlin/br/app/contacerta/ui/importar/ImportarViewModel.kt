package br.app.contacerta.ui.importar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.arquivos.ArquivoEscolhido
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.files.ArquivoIlegivelException
import br.app.contacerta.data.repo.ImportacaoRepository
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

/** Motivos de erro mostrados na tela de importação. */
enum class ErroImportacao {
    /** Arquivo ilegível ou de formato desconhecido (US4-8). */
    FORMATO,

    /** Nenhuma aba com as colunas Data e Descrição (US4-8). */
    SEM_ABAS,

    /** Falha ao gravar (ex.: armazenamento cheio); nada mudou. */
    GRAVACAO,
}

/** Etapas da importação (US4). */
sealed interface EtapaImportacao {
    data object Inicio : EtapaImportacao

    /** Já existem lançamentos: o usuário escolhe acrescentar ou substituir (US4-5). */
    data class EscolhendoModo(
        val nomeArquivo: String,
    ) : EtapaImportacao

    /** Lendo o arquivo; pode ser cancelado. */
    data class Lendo(
        val nomeArquivo: String,
        val linhasLidas: Int,
    ) : EtapaImportacao

    /** Resumo antes de confirmar (FR-023). Em "substituir", pede confirmação explícita. */
    data class Resumo(
        val plano: PlanoImportacao,
        val confirmandoSubstituir: Boolean = false,
    ) : EtapaImportacao

    data object Gravando : EtapaImportacao

    data class Concluida(
        val importados: Int,
    ) : EtapaImportacao

    data class Erro(
        val tipo: ErroImportacao,
    ) : EtapaImportacao
}

/** Estado da tela de importação. */
data class ImportarUiState(
    val etapa: EtapaImportacao = EtapaImportacao.Inicio,
    /** Última importação, se puder ser desfeita (FR-023a). */
    val desfazivel: ImportacaoRegistrada? = null,
    val confirmandoDesfazer: Boolean = false,
    /** Mensagem rápida (importação desfeita ou falha ao desfazer). */
    val aviso: AvisoImportacao? = null,
)

/** Avisos de uma linha mostrados depois de desfazer. */
enum class AvisoImportacao { DESFEITA, ERRO_DESFAZER }

@HiltViewModel
class ImportarViewModel
    @Inject
    constructor(
        private val repo: ImportacaoRepository,
        private val arquivos: ArquivosDoAparelho,
    ) : ViewModel() {
        private val etapa = MutableStateFlow<EtapaImportacao>(EtapaImportacao.Inicio)
        private val confirmandoDesfazer = MutableStateFlow(false)
        private val aviso = MutableStateFlow<AvisoImportacao?>(null)
        private var escolhido: ArquivoEscolhido? = null
        private var leitura: Job? = null

        val estado: StateFlow<ImportarUiState> =
            combine(etapa, repo.observarUltima(), confirmandoDesfazer, aviso) { e, ultima, confirmando, a ->
                ImportarUiState(e, ultima?.takeIf { it.podeDesfazer }, confirmando, a)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ImportarUiState())

        /** O usuário escolheu um arquivo no seletor do Android. */
        fun escolher(uri: String) {
            leitura?.cancel()
            leitura =
                viewModelScope.launch {
                    val arquivo =
                        try {
                            arquivos.copiarParaCache(uri)
                        } catch (e: IOException) {
                            Timber.w(e, "Falha ao copiar o arquivo escolhido")
                            etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
                            return@launch
                        }
                    descartarArquivo()
                    escolhido = arquivo
                    if (repo.temLancamentos()) {
                        etapa.value = EtapaImportacao.EscolhendoModo(arquivo.nome)
                    } else {
                        analisar(arquivo, ModoImportacao.ACRESCENTAR)
                    }
                }
        }

        /** Modo escolhido quando já existem lançamentos. */
        fun escolherModo(modo: ModoImportacao) {
            val arquivo = escolhido ?: return
            leitura?.cancel()
            leitura = viewModelScope.launch { analisar(arquivo, modo) }
        }

        private suspend fun analisar(
            arquivo: ArquivoEscolhido,
            modo: ModoImportacao,
        ) {
            etapa.value = EtapaImportacao.Lendo(arquivo.nome, 0)
            try {
                val plano =
                    repo.analisar(arquivo.arquivo, arquivo.nome, modo) { lidas ->
                        etapa.update { if (it is EtapaImportacao.Lendo) it.copy(linhasLidas = lidas) else it }
                    }
                etapa.value =
                    if (plano.resumo.semAbasValidas) EtapaImportacao.Erro(ErroImportacao.SEM_ABAS) else EtapaImportacao.Resumo(plano)
            } catch (e: ArquivoIlegivelException) {
                Timber.w(e, "Arquivo ilegível")
                etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
            } catch (e: IOException) {
                Timber.w(e, "Falha ao ler o arquivo")
                etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
            }
        }

        /** Cancela a leitura ou o resumo; nada foi gravado. */
        fun cancelar() {
            leitura?.cancel()
            descartarArquivo()
            etapa.value = EtapaImportacao.Inicio
        }

        /** "Importar" no resumo. No modo substituir, primeiro pede confirmação. */
        fun importar() {
            val resumo = etapa.value as? EtapaImportacao.Resumo ?: return
            if (resumo.plano.modo == ModoImportacao.SUBSTITUIR && !resumo.confirmandoSubstituir) {
                etapa.value = resumo.copy(confirmandoSubstituir = true)
                return
            }
            gravar(resumo.plano)
        }

        /** Fecha a confirmação de "substituir tudo" sem gravar. */
        fun voltarDaConfirmacao() {
            etapa.update { if (it is EtapaImportacao.Resumo) it.copy(confirmandoSubstituir = false) else it }
        }

        private fun gravar(plano: PlanoImportacao) {
            etapa.value = EtapaImportacao.Gravando
            viewModelScope.launch {
                etapa.value =
                    try {
                        repo.aplicar(plano)
                        descartarArquivo()
                        EtapaImportacao.Concluida(plano.resumo.importados)
                    } catch (e: FalhaDeGravacaoException) {
                        Timber.w(e, "Falha ao gravar a importação")
                        EtapaImportacao.Erro(ErroImportacao.GRAVACAO)
                    }
            }
        }

        /** Volta ao início (outra importação, ou depois de um erro). */
        fun recomecar() {
            cancelar()
        }

        fun pedirDesfazer() {
            confirmandoDesfazer.value = true
        }

        fun cancelarDesfazer() {
            confirmandoDesfazer.value = false
        }

        /** Desfaz a última importação no modo acrescentar (FR-023a). */
        fun confirmarDesfazer() {
            val alvo = estado.value.desfazivel ?: return
            confirmandoDesfazer.value = false
            viewModelScope.launch {
                aviso.value =
                    try {
                        if (repo.desfazer(alvo.id)) AvisoImportacao.DESFEITA else null
                    } catch (e: FalhaDeGravacaoException) {
                        Timber.w(e, "Falha ao desfazer a importação")
                        AvisoImportacao.ERRO_DESFAZER
                    }
            }
        }

        /** O aviso já foi mostrado. */
        fun avisoMostrado() {
            aviso.value = null
        }

        private fun descartarArquivo() {
            escolhido?.let { arquivos.descartar(it) }
            escolhido = null
        }

        override fun onCleared() {
            descartarArquivo()
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
