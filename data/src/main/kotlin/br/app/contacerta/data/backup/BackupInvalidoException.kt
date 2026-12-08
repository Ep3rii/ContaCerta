package br.app.contacerta.data.backup

import java.io.IOException

/** O arquivo não pode ser restaurado por [motivo]; nada foi alterado. */
class BackupInvalidoException(
    val motivo: MotivoBackupInvalido,
    causa: Throwable? = null,
    detalhe: String = "esperado um arquivo .contacerta íntegro",
) : IOException("Backup inválido: motivo=$motivo; $detalhe", causa)
