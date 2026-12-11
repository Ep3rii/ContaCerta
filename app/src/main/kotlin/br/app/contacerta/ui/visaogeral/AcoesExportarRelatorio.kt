package br.app.contacerta.ui.visaogeral

import br.app.contacerta.data.files.FormatoRelatorio

/** Ações do botão "Exportar relatório": salvar em arquivo ou compartilhar, no formato escolhido. */
data class AcoesExportarRelatorio(
    val onSalvar: (FormatoRelatorio) -> Unit = {},
    val onCompartilhar: (FormatoRelatorio) -> Unit = {},
)
