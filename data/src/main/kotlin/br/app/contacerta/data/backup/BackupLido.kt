package br.app.contacerta.data.backup

/** Backup lido e validado, pronto para aplicar. */
data class BackupLido(
    val manifesto: Manifesto,
    val conteudo: ConteudoBackup,
)
