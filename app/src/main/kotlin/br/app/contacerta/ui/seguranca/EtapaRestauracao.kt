package br.app.contacerta.ui.seguranca

import br.app.contacerta.data.backup.MotivoBackupInvalido

/** Etapas da restauração (contracts/backup-format.md › Restauração). */
sealed interface EtapaRestauracao {
    /** Nada em andamento. */
    data object Nenhuma : EtapaRestauracao

    /** Lendo ou gravando. */
    data object Processando : EtapaRestauracao

    /** Backup protegido: pedir a senha ([senhaIncorreta] depois de uma tentativa errada). */
    data class PedirSenha(
        val senhaIncorreta: Boolean = false,
    ) : EtapaRestauracao

    /** O app já tem dados: escolher substituir ou mesclar. */
    data class EscolherModo(
        val lancamentos: Int,
    ) : EtapaRestauracao

    /** Segunda confirmação de "substituir tudo". */
    data object ConfirmarSubstituir : EtapaRestauracao

    /** Concluída. */
    data class Concluida(
        val gravados: Int,
        val ignorados: Int,
    ) : EtapaRestauracao

    /** Recusada; nada foi alterado. */
    data class Erro(
        val motivo: MotivoBackupInvalido?,
    ) : EtapaRestauracao
}
