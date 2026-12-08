package br.app.contacerta.data.arquivonuvem

import java.io.IOException

/** O serviço não mantém o acesso ao arquivo depois que o app fecha (FR-003). */
class AcessoNaoMantidoException(
    causa: Throwable? = null,
) : IOException("O serviço não mantém o acesso ao arquivo", causa)
