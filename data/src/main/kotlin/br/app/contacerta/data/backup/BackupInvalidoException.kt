package br.app.contacerta.data.backup

import java.io.IOException

/** O arquivo não pode ser restaurado por [motivo]; nada foi alterado. */
class BackupInvalidoException(
    val motivo: MotivoBackupInvalido,
    causa: Throwable? = null,
) : IOException("Backup inválido: $motivo", causa)
