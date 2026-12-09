package br.app.contacerta.ui.importar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.arquivos.ArquivoEscolhido
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.files.ArquivoIlegivelException
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.repo.ImportacaoRepository
import br.app.contacerta.data.repo.MapeamentosSalvos
import br.app.contacerta.domain.importacao.AbaInspecionada
import br.app.contacerta.domain.importacao.Correcoes
import br.app.contacerta.domain.importacao.DuvidaDaAba
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class ImportarViewModel
    @Inject
    constructor(
        private val repo: ImportacaoRepository,
        private val arquivos: ArquivosDoAparelho,
        private val salvos: MapeamentosSalvos,
        private val cadastros: CadastroRepository,
    ) : ViewModel() {
        private val etapa = MutableStateFlow<EtapaImportacao>(EtapaImportacao.Inicio)
        private val confirmandoDesfazer = MutableStateFlow(false)
        private val aviso = MutableStateFlow<AvisoImportacao?>(null)
        private var escolhido: ArquivoEscolhido? = null
        private var leitura: Job? = null
        private var inspecao: List<AbaInspecionada> = emptyList()
        private var mapeamentos: Map<String, MapeamentoManual> = emptyMap()
        private var modoEscolhido: ModoImportacao? = null
        private var correcoes = Correcoes()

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
                            RegistroDeEventos.aviso("falha_copiar_arquivo_escolhido", e)
                            etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
                            return@launch
                        }
                    descartarArquivo()
                    escolhido = arquivo
                    modoEscolhido = null
                    correcoes = Correcoes()
                    inspecionar(arquivo)
                }
        }

        /**
         * Lê o começo das abas (spec 010), aplica os ajustes guardados e pergunta só quando o app não tem certeza:
         * nenhuma aba reconhecível, ou valor único sem sinal.
         */
        private suspend fun inspecionar(arquivo: ArquivoEscolhido) {
            inspecao =
                try {
                    repo.inspecionar(arquivo.arquivo, arquivo.nome)
                } catch (e: ArquivoIlegivelException) {
                    RegistroDeEventos.aviso("arquivo_ilegivel", e)
                    etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
                    return
                } catch (e: IOException) {
                    RegistroDeEventos.aviso("falha_ler_arquivo", e)
                    etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
                    return
                }
            mapeamentos = inspecao.mapNotNull { a -> a.assinatura(a.sugerido)?.let { salvos.obter(it) }?.let { a.nome to it } }.toMap()
            val algumaReconhecida = inspecao.any { it.duvida != DuvidaDaAba.SEM_CABECALHO || it.nome in mapeamentos }
            val pendentes =
                inspecao.filter { a ->
                    a.nome !in mapeamentos && (a.duvida == DuvidaDaAba.SENTIDO_DO_VALOR || (a.duvida != null && !algumaReconhecida))
                }
            if (pendentes.isEmpty()) seguir(arquivo) else mapear(pendentes.map { it.nome })
        }

        private suspend fun mapear(pendentes: List<String>) {
            val contas = cadastros.observarContas().first().filterNot { it.arquivada }.map { it.nome }
            etapa.value = EtapaImportacao.Mapeando(EdicaoDoMapa.de(inspecao, mapeamentos, pendentes), contas)
        }

        private suspend fun seguir(arquivo: ArquivoEscolhido) {
            val modo = modoEscolhido
            when {
                modo != null -> analisar(arquivo, modo)
                repo.temLancamentos() -> etapa.value = EtapaImportacao.EscolhendoModo(arquivo.nome)
                else -> analisar(arquivo, ModoImportacao.ACRESCENTAR)
            }
        }

        /** Uma mudança na tela "Ajuste as colunas". */
        fun editarMapa(mudanca: (EdicaoDoMapa) -> EdicaoDoMapa) {
            etapa.update { if (it is EtapaImportacao.Mapeando) it.copy(edicao = mudanca(it.edicao)) else it }
        }

        /** "Ajustar colunas" no resumo: abre o ajuste com o que está sendo usado. */
        fun ajustarColunas() {
            val resumo = etapa.value as? EtapaImportacao.Resumo ?: return
            if (inspecao.isEmpty()) return
            modoEscolhido = resumo.plano.modo
            viewModelScope.launch { mapear(resumo.plano.resumo.abasLidas.take(1)) }
        }

        /** "Continuar" no ajuste: guarda as escolhas para a próxima planilha igual e lê o arquivo com elas. */
        fun confirmarMapa() {
            val mapa = etapa.value as? EtapaImportacao.Mapeando ?: return
            val arquivo = escolhido ?: return
            if (!mapa.edicao.podeContinuar) return
            mapeamentos = mapeamentos + mapa.edicao.escolhas
            leitura?.cancel()
            leitura =
                viewModelScope.launch {
                    mapa.edicao.escolhas.forEach { (nome, m) ->
                        inspecao.firstOrNull { it.nome == nome }?.assinatura(m)?.let { salvos.salvar(it, m) }
                    }
                    seguir(arquivo)
                }
        }

        /** Modo escolhido quando já existem lançamentos. */
        fun escolherModo(modo: ModoImportacao) {
            val arquivo = escolhido ?: return
            modoEscolhido = modo
            leitura?.cancel()
            leitura = viewModelScope.launch { analisar(arquivo, modo) }
        }

        /** Uma correção na revisão antes de importar (spec 011): o resumo é refeito com ela, sem gravar nada. */
        fun corrigir(mudanca: (Correcoes) -> Correcoes) {
            val resumo = etapa.value as? EtapaImportacao.Resumo ?: return
            val arquivo = escolhido ?: return
            correcoes = mudanca(correcoes)
            leitura?.cancel()
            leitura = viewModelScope.launch { analisar(arquivo, resumo.plano.modo, mostrarLeitura = false) }
        }

        private suspend fun analisar(
            arquivo: ArquivoEscolhido,
            modo: ModoImportacao,
            mostrarLeitura: Boolean = true,
        ) {
            if (mostrarLeitura) etapa.value = EtapaImportacao.Lendo(arquivo.nome, 0)
            try {
                val plano =
                    repo.analisar(arquivo.arquivo, arquivo.nome, modo, mapeamentos, correcoes) { lidas ->
                        etapa.update { if (it is EtapaImportacao.Lendo) it.copy(linhasLidas = lidas) else it }
                    }
                etapa.value =
                    if (plano.resumo.semAbasValidas) {
                        EtapaImportacao.Erro(ErroImportacao.SEM_ABAS)
                    } else {
                        EtapaImportacao.Resumo(plano, correcoes = correcoes, opcoes = OpcoesDaRevisao.de(cadastros))
                    }
            } catch (e: ArquivoIlegivelException) {
                RegistroDeEventos.aviso("arquivo_ilegivel", e)
                etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
            } catch (e: IOException) {
                RegistroDeEventos.aviso("falha_ler_arquivo", e)
                etapa.value = EtapaImportacao.Erro(ErroImportacao.FORMATO)
            }
        }

        /** Cancela a leitura, o ajuste ou o resumo, ou volta ao início depois de um erro; nada foi gravado. */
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
                        RegistroDeEventos.aviso("falha_gravar_importacao", e)
                        EtapaImportacao.Erro(ErroImportacao.GRAVACAO)
                    }
            }
        }

        /** Abre ou fecha a confirmação de "desfazer a última importação". */
        fun mostrarDesfazer(aberta: Boolean) {
            confirmandoDesfazer.value = aberta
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
                        RegistroDeEventos.aviso("falha_desfazer_importacao", e)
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
