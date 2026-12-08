package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Id

/** Importação já gravada, como aparece na opção "Desfazer última importação" (FR-023a). */
data class ImportacaoRegistrada(
    val id: Id,
    val nomeArquivo: String,
    /** Instante da importação (epoch ms). */
    val iniciadaEm: Long,
    val modo: ModoImportacao,
    val importados: Int,
    val desfeita: Boolean,
) {
    /** Só a última importação no modo acrescentar, ainda não desfeita, pode ser desfeita. */
    val podeDesfazer: Boolean get() = modo == ModoImportacao.ACRESCENTAR && !desfeita
}
