package br.app.contacerta.ui.lancamentos

import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.repo.ExportacaoRepository
import br.app.contacerta.di.Agora
import javax.inject.Inject

/** O que a lista usa para exportar: o gerador de planilhas, os arquivos do aparelho e o relógio do nome sugerido. */
class ApoioExportacao
    @Inject
    constructor(
        val exportacao: ExportacaoRepository,
        val arquivos: ArquivosDoAparelho,
        val agora: Agora,
    )
