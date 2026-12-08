package br.app.contacerta.data.backup

import java.security.GeneralSecurityException

/** Senha errada ou arquivo alterado: a tag GCM não confere e nada é restaurado. */
class SenhaIncorretaException(
    causa: Throwable? = null,
) : GeneralSecurityException("Senha incorreta ou arquivo danificado", causa)
