package br.app.contacerta.data.arquivonuvem

import java.io.IOException

/** O arquivo foi apagado ou movido, ou o acesso a ele foi retirado. */
class ArquivoInacessivelException(
    causa: Throwable? = null,
) : IOException("Arquivo inacessível: esperado um arquivo existente e com acesso permitido", causa)
