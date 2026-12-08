package br.app.contacerta.ui.importar

import br.app.contacerta.domain.importacao.PlanoImportacao

/** Etapas da importação (US4). */
sealed interface EtapaImportacao {
    data object Inicio : EtapaImportacao

    /** Já existem lançamentos: o usuário escolhe acrescentar ou substituir (US4-5). */
    data class EscolhendoModo(
        val nomeArquivo: String,
    ) : EtapaImportacao

    /** Lendo o arquivo; pode ser cancelado. */
    data class Lendo(
        val nomeArquivo: String,
        val linhasLidas: Int,
    ) : EtapaImportacao

    /** Resumo antes de confirmar (FR-023). Em "substituir", pede confirmação explícita. */
    data class Resumo(
        val plano: PlanoImportacao,
        val confirmandoSubstituir: Boolean = false,
    ) : EtapaImportacao

    data object Gravando : EtapaImportacao

    data class Concluida(
        val importados: Int,
    ) : EtapaImportacao

    data class Erro(
        val tipo: ErroImportacao,
    ) : EtapaImportacao
}
