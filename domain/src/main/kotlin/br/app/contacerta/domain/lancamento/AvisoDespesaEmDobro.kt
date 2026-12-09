package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento

/**
 * Quem já registra as compras num cartão de crédito e também lança a fatura como saída na categoria "Cartão de Crédito"
 * conta a mesma despesa duas vezes (spec 006, edge case). O app avisa, mas deixa salvar.
 */
object AvisoDespesaEmDobro {
    private val NOME = TextoNormalizado.normalizar("Cartão de Crédito")

    /** `true` se a saída usa a categoria de fatura e há um cartão de crédito cadastrado. */
    fun mostrar(
        form: FormularioLancamento,
        categorias: List<Categoria>,
        contas: List<Conta>,
    ): Boolean =
        form.tipo == TipoLancamento.SAIDA &&
            categorias.any { it.id == form.categoriaId && it.nomeNorm == NOME } &&
            contas.any { it.tipo == TipoConta.CARTAO_CREDITO && !it.arquivada }
}
