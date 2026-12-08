package br.app.contacerta.data.files

import java.io.IOException

/** O arquivo não pôde ser lido como planilha (corrompido, protegido por senha ou de outro formato) — US4-8. */
class ArquivoIlegivelException(
    mensagem: String,
    causa: Throwable? = null,
) : IOException(mensagem, causa)
