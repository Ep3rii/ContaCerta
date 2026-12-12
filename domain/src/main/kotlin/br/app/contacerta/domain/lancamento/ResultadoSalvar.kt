package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Id

/** Resultado de salvar o formulário. */
sealed interface ResultadoSalvar {
    /**
     * Gravado. [desfazer] é o id do lançamento novo que um "Desfazer" pode excluir (spec 019, O5): só num lançamento
     * novo sem parcelas e sem repetição; numa transferência, um dos lados (a exclusão leva os dois).
     */
    data class Sucesso(
        val desfazer: Id? = null,
    ) : ResultadoSalvar

    data class Invalido(
        val erros: Map<CampoLancamento, ErroCampo>,
    ) : ResultadoSalvar

    /** O formulário deve ser mantido para o usuário tentar de novo (edge case "armazenamento cheio"). */
    data class FalhaGravacao(
        val causa: Throwable,
    ) : ResultadoSalvar
}
