package br.app.contacerta.testutil

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta

object Dados {
    val nubank = Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val inter = Conta("inter", "Inter", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val necessidades = Grupo("g-nec", "Necessidades", FaixaRegra.NECESSIDADES)
    val desejos = Grupo("g-des", "Desejos", FaixaRegra.DESEJOS)
    val transferencia = Grupo("g-tr", "Transferência", FaixaRegra.NENHUMA)
    val alimentacao = Categoria("c-ali", "Alimentação", TipoCategoria.DESPESA, grupoPadraoId = necessidades.id)
    val lazer = Categoria("c-laz", "Lazer e Bem-estar", TipoCategoria.DESPESA, grupoPadraoId = desejos.id)
    val receitas = Categoria("c-rec", "Receitas", TipoCategoria.RECEITA)
    val transfSaida = Categoria("c-ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)
    val transfEntrada =
        Categoria("c-te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)
    val mercado = Subcategoria("s-mer", alimentacao.id, "Mercado")
}
