package br.app.contacerta.ui.importar

import br.app.contacerta.domain.importacao.Correcoes
import br.app.contacerta.domain.importacao.PlanoImportacao

/** Etapas da importação (US4). */
sealed interface EtapaImportacao {
    data object Inicio : EtapaImportacao

    /** Já existem lançamentos: o usuário escolhe acrescentar ou substituir (US4-5). */
    data class EscolhendoModo(
        val nomeArquivo: String,
    ) : EtapaImportacao

    /** O app não tem certeza das colunas: a pessoa ajusta (spec 010). [contas] são as opções de conta padrão. */
    data class Mapeando(
        val edicao: EdicaoDoMapa,
        val contas: List<String>,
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
        /** O que a pessoa corrigiu na revisão (spec 011). */
        val correcoes: Correcoes = Correcoes(),
        val opcoes: OpcoesDaRevisao = OpcoesDaRevisao(),
    ) : EtapaImportacao

    data object Gravando : EtapaImportacao

    data class Concluida(
        val importados: Int,
    ) : EtapaImportacao

    data class Erro(
        val tipo: ErroImportacao,
    ) : EtapaImportacao
}
