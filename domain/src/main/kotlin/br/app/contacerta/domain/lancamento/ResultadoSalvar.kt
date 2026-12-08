package br.app.contacerta.domain.lancamento

/** Resultado de salvar o formulário. */
sealed interface ResultadoSalvar {
    data object Sucesso : ResultadoSalvar

    data class Invalido(
        val erros: Map<CampoLancamento, ErroCampo>,
    ) : ResultadoSalvar

    /** O formulário deve ser mantido para o usuário tentar de novo (edge case "armazenamento cheio"). */
    data class FalhaGravacao(
        val causa: Throwable,
    ) : ResultadoSalvar
}
