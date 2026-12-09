package br.app.contacerta.ui.mais

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra

/** Estado do formulário de metas: nome de cada faixa e texto de cada percentual. */
data class MetasUiState(
    val carregando: Boolean = true,
    val necessidades: String = "",
    val desejos: String = "",
    val futuro: String = "",
    /** Nome digitado de cada faixa; ausente = nome padrão, ainda não mexido. */
    val nomes: Map<FaixaRegra, String> = emptyMap(),
    val erroGravacao: Boolean = false,
) {
    /** Metas digitadas, ou `null` se algum campo não for um número inteiro. */
    val config: ConfigUsuario?
        get() {
            val n = necessidades.toIntOrNull() ?: return null
            val d = desejos.toIntOrNull() ?: return null
            val f = futuro.toIntOrNull() ?: return null
            return ConfigUsuario(
                n,
                d,
                f,
                nomes[FaixaRegra.NECESSIDADES]?.let(ConfigUsuario::limparNome),
                nomes[FaixaRegra.DESEJOS]?.let(ConfigUsuario::limparNome),
                nomes[FaixaRegra.FUTURO]?.let(ConfigUsuario::limparNome),
            )
        }

    /** Soma dos campos preenchidos. */
    val soma: Int get() = listOf(necessidades, desejos, futuro).sumOf { it.toIntOrNull() ?: 0 }

    /** Pode salvar: os três campos válidos e somando 100% (US6-5). */
    val valido: Boolean get() = config?.valida == true
}
