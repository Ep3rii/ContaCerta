package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.TipoCategoria

/**
 * As 22 categorias da planilha de referência, que eram a lista sugerida até a spec 008. Os testes golden comparam com
 * o protótipo, que classifica os lançamentos por elas.
 */
object CategoriasDaReferencia {
    private val categorias =
        listOf(
            "Poupança e Investimentos" to TipoCategoria.AMBOS,
            "Receitas" to TipoCategoria.RECEITA,
            "TRANSF ENTRADA" to TipoCategoria.TRANSFERENCIA,
            "TRANSF SAIDA" to TipoCategoria.TRANSFERENCIA,
            "Alimentação" to TipoCategoria.DESPESA,
            "Dívidas e Ônus Reais" to TipoCategoria.DESPESA,
            "Não Classificado" to TipoCategoria.AMBOS,
            "Saúde" to TipoCategoria.DESPESA,
            "Transporte" to TipoCategoria.DESPESA,
            "Compras Pessoais" to TipoCategoria.DESPESA,
            "Despesas Gerais" to TipoCategoria.DESPESA,
            "Pagamentos a Terceiros" to TipoCategoria.AMBOS,
            "Contas Essenciais" to TipoCategoria.DESPESA,
            "Cartão de Crédito" to TipoCategoria.DESPESA,
            "Despesas Bancárias" to TipoCategoria.DESPESA,
            "Lazer e Bem-estar" to TipoCategoria.DESPESA,
            "Moradia" to TipoCategoria.DESPESA,
            "Impostos e Taxas" to TipoCategoria.DESPESA,
            "Doações e Ajuda Familiar" to TipoCategoria.AMBOS,
            "Educação" to TipoCategoria.DESPESA,
            "Reembolsos" to TipoCategoria.RECEITA,
            "Saques" to TipoCategoria.AMBOS,
        )

    /** Categorias por nome, com id = nome. */
    val porNome: Map<String, Categoria> =
        categorias.mapIndexed { i, (nome, tipo) -> nome to Categoria(nome, nome, tipo, ordem = i) }.toMap()
}
