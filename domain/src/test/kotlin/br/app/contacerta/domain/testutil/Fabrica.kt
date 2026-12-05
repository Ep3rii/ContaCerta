package br.app.contacerta.domain.testutil

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate

/** Dados de teste (nunca empacotados no app — FR-026). */
object Fabrica {
    val nubank = Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val inter = Conta("inter", "Inter", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val bb = Conta("bb", "Banco do Brasil", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val antiga = Conta("antiga", "Conta antiga", TipoConta.CORRENTE, cor = 0, icone = "banco", arquivada = true)

    val necessidades = Grupo("g-nec", "Necessidades", FaixaRegra.NECESSIDADES)
    val transferencia = Grupo("g-tr", "Transferência", FaixaRegra.NENHUMA)
    val receita = Grupo("g-rec", "Receita", FaixaRegra.NENHUMA)

    val alimentacao = Categoria("c-ali", "Alimentação", TipoCategoria.DESPESA, grupoPadraoId = necessidades.id)
    val receitas = Categoria("c-rec", "Receitas", TipoCategoria.RECEITA, grupoPadraoId = receita.id)
    val naoClassificado = Categoria("c-nc", "Não Classificado", TipoCategoria.AMBOS)
    val transfEntrada =
        Categoria("c-te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)
    val transfSaida = Categoria("c-ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)

    val mercado = Subcategoria("s-mer", alimentacao.id, "Mercado")
    val salario = Subcategoria("s-sal", receitas.id, "Salário")

    val contas = listOf(nubank, inter, bb, antiga)
    val categorias = listOf(alimentacao, receitas, naoClassificado, transfEntrada, transfSaida)
    val subcategorias = listOf(mercado, salario)

    fun lancamento(
        id: String = "l1",
        data: LocalDate = LocalDate(2026, 3, 10),
        descricao: String = "Supermercado",
        categoria: Categoria = alimentacao,
        conta: Conta = nubank,
        entrada: Long = 0,
        saida: Long = 0,
        transfEntrada: Long = 0,
        transfSaida: Long = 0,
        tipo: TipoLancamento = TipoLancamento.SAIDA,
        grupoId: String = necessidades.id,
    ) = Lancamento(
        id = id,
        data = data,
        tipo = tipo,
        contaId = conta.id,
        descricao = descricao,
        categoriaId = categoria.id,
        grupoId = grupoId,
        entrada = Money(entrada),
        saida = Money(saida),
        transfEntrada = Money(transfEntrada),
        transfSaida = Money(transfSaida),
    )
}
