package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PagarFaturaTest {
    private val repo = LancamentoRepositoryFake()
    private val cartao =
        Fabrica.nubank.copy(
            id = "cartao",
            nome = "Cartão",
            tipo = TipoConta.CARTAO_CREDITO,
            diaFechamento = 5,
            diaVencimento = 12,
        )
    private val contas = Fabrica.contas + cartao
    private val contexto = ContextoCadastros(contas, Fabrica.categorias, Fabrica.subcategorias)

    @Test
    fun `pagar parte da fatura transfere da conta para o cartao e deixa o resto a pagar`() =
        runTest {
            repo.salvar(Fabrica.lancamento(id = "c", data = LocalDate(2026, 3, 1), saida = 500_00, conta = cartao))
            val hoje = LocalDate(2026, 3, 10)
            val fatura = FaturasDoCartao.calcular(cartao, repo.ativos.value.values.toList(), hoje).first { it.total.isPositive }
            val r =
                PagarFatura(
                    SalvarLancamento(repo),
                )(cartao, fatura, Fabrica.inter.id, Money(300_00), hoje, contexto, listOf(Fabrica.necessidades, Fabrica.transferencia))
            assertIs<ResultadoSalvar.Sucesso>(r)
            val pagamento = repo.ativos.value.values.filter { it.ehTransferencia }
            assertEquals(setOf(Fabrica.inter.id, cartao.id), pagamento.map { it.contaId }.toSet())
            assertEquals("Fatura Cartão de março", pagamento.first().descricao)
            assertEquals(
                Money(200_00),
                FaturasDoCartao.calcular(cartao, repo.ativos.value.values.toList(), hoje).first {
                    it.total.isPositive
                }.falta,
            )
        }

    @Test
    fun `aviso de despesa em dobro so com a categoria de fatura e um cartao cadastrado`() {
        val fatura = Categoria("cc", "Cartão de Crédito", TipoCategoria.DESPESA)
        val form = FormularioLancamento(tipo = TipoLancamento.SAIDA, categoriaId = "cc")
        assertTrue(AvisoDespesaEmDobro.mostrar(form, listOf(fatura), contas))
        assertFalse(AvisoDespesaEmDobro.mostrar(form, listOf(fatura), Fabrica.contas))
        assertFalse(AvisoDespesaEmDobro.mostrar(form.copy(categoriaId = Fabrica.alimentacao.id), Fabrica.categorias + fatura, contas))
    }
}
