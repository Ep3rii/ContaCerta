package br.app.contacerta.ui.visaogeral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.files.FormatoRelatorio
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/** Exporta o relatório completo do período escolhido, para salvar ou compartilhar (spec 014, US4). */
@HiltViewModel
class ExportarRelatorioViewModel
    @Inject
    constructor(
        private val controlePeriodo: ControlePeriodo,
        private val exportar: ExportarRelatorio,
        private val arquivos: ArquivosDoAparelho,
    ) : ViewModel() {
        private val _eventos = Channel<EventoRelatorio>(Channel.BUFFERED)
        val eventos: Flow<EventoRelatorio> = _eventos.receiveAsFlow()

        /** Nome sugerido no seletor de arquivos. */
        fun nomeSugerido(formato: FormatoRelatorio): String = exportar.nomeSugerido(formato)

        /** Grava no arquivo que a pessoa escolheu ([uri]). */
        fun salvarEm(
            formato: FormatoRelatorio,
            uri: String,
        ) {
            viewModelScope.launch {
                val ok = tentar { arquivos.abrirSaida(uri).use { exportar.gravar(formato, periodo(), it) } }
                _eventos.send(if (ok) EventoRelatorio.Salvo else EventoRelatorio.Falha)
            }
        }

        /** Gera um arquivo temporário e pede o compartilhamento do Android. */
        fun compartilhar(formato: FormatoRelatorio) {
            viewModelScope.launch {
                val arquivo = arquivos.novoArquivoParaCompartilhar(nomeSugerido(formato))
                val ok = tentar { arquivo.outputStream().use { exportar.gravar(formato, periodo(), it) } }
                _eventos.send(
                    if (ok) {
                        EventoRelatorio.Compartilhar(
                            arquivos.uriParaCompartilhar(arquivo),
                            formato.tipoMime,
                        )
                    } else {
                        EventoRelatorio.Falha
                    },
                )
            }
        }

        private suspend fun periodo() = controlePeriodo.estado.first().periodo

        private suspend fun tentar(acao: suspend () -> Unit): Boolean =
            try {
                acao()
                true
            } catch (e: IOException) {
                RegistroDeEventos.aviso("falha_exportar_relatorio", e)
                false
            }
    }
