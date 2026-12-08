package br.app.contacerta.domain.importacao

/** Resumo mostrado antes de confirmar a importação (FR-023). */
data class ResumoImportacao(
    val abasLidas: List<String>,
    val abasIgnoradas: List<String>,
    val importados: Int,
    val duplicados: Int,
    val semData: Int,
    val semValor: Int,
    val invalidas: Int,
    val contasCriadas: List<String>,
    val categoriasCriadas: List<String>,
    val subcategoriasCriadas: List<String>,
    val gruposCriados: List<String>,
) {
    /** `true` se nenhuma aba tinha as colunas "Data" e "Descrição" (US4-8): nada é alterado. */
    val semAbasValidas: Boolean get() = abasLidas.isEmpty()
}
