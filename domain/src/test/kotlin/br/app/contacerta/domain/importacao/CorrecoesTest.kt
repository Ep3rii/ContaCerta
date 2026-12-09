package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CorrecoesTest {
    private fun linha(vararg c: String) = c.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }

    private val mapa = MapeamentoColunas.deCabecalho(linha("Data", "Descrição", "Categoria", "Valor"))!!
    private val nubank = Conta("nu", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco")
    private val atual = EstadoAtual(listOf(nubank), emptyList(), emptyList(), emptyList(), emptySet())

    private fun ler(): LeituraPlanilha {
        val leitura = LeituraPlanilha()
        val parser = ParserLinha(mapa, "Extrato")
        leitura.lerAba("Extrato")
        listOf(
            linha("10/03/2026", "Mercado", "Comida", "-50,00"),
            linha("31/02/2026", "Farmácia", "Saúde", "-20,00"),
            linha("12/03/2026", "Padaria", "Comida", "12,3,4"),
            linha("", "Saldo anterior", "", ""),
        ).forEachIndexed { i, c -> leitura.registrar(parser.interpretar(c), parser.problema(c, "Extrato", i + 2)) }
        return leitura
    }

    private fun montar(correcoes: Correcoes = Correcoes()) =
        ler().montar("x.csv", ModoImportacao.ACRESCENTAR, atual, "imp", correcoes = correcoes, novoId = { "id" })

    @Test
    fun `linhas com problema ficam guardadas com o motivo e o texto original`() {
        val p = montar()
        assertEquals(listOf(MotivoProblema.DATA, MotivoProblema.VALOR), p.problemas.map { it.motivo })
        val farmacia = p.problemas[0]
        assertEquals("Extrato#3", farmacia.chave)
        assertEquals("31/02/2026", farmacia.textoData)
        assertEquals("-20,00", farmacia.textoValor)
        assertEquals("Farmácia", farmacia.rascunho.descricao)
        assertEquals(1, p.resumo.importados)
        // "Saldo anterior" continua contado sem data, mas sem valor não entra na revisão.
        assertEquals(2, p.resumo.semData)
        assertEquals(1, p.resumo.invalidas)
    }

    @Test
    fun `linha corrigida entra no plano e sai da contagem de problemas`() {
        val c =
            Correcoes()
                .comLinha("Extrato#3", LinhaCorrigida(LocalDate(2026, 2, 28), Money(2_000), saida = true))
                .comLinha("Extrato#4", LinhaCorrigida(LocalDate(2026, 3, 12), Money(1_234), saida = false))
        val p = montar(c)
        assertEquals(3, p.resumo.importados)
        assertEquals(1, p.resumo.semData)
        assertEquals(0, p.resumo.invalidas)
        val farmacia = p.lancamentos.single { it.descricao == "Farmácia" }
        assertEquals(Money(2_000), farmacia.saida)
        assertEquals(LocalDate(2026, 2, 28), farmacia.data)
        assertEquals(Money(1_234), p.lancamentos.single { it.descricao == "Padaria" }.entrada)
        assertEquals(
            p,
            montar(c.comLinha("Extrato#4", null).comLinha("Extrato#4", LinhaCorrigida(LocalDate(2026, 3, 12), Money(1_234), false))),
        )
    }

    @Test
    fun `categoria e conta novas trocadas por existentes nao sao criadas`() {
        val p0 = montar()
        assertEquals(listOf("Comida"), p0.resumo.categoriasCriadas)
        assertEquals(listOf("Extrato"), p0.resumo.contasCriadas)
        val p = montar(Correcoes().comCategoria("Comida", "Alimentação").comConta("extrato", "Nubank"))
        assertEquals(listOf("Alimentação"), p.resumo.categoriasCriadas)
        assertTrue(p.resumo.contasCriadas.isEmpty())
        assertTrue(p.lancamentos.all { it.contaId == "nu" })
    }

    @Test
    fun `para todas troca todas as categorias novas e criar volta ao original`() {
        val c = Correcoes().comTodasCategorias(listOf("Comida", "Saúde"), "Outros")
        assertEquals(mapOf("Comida" to "Outros", "Saúde" to "Outros"), c.categorias)
        assertTrue(c.comTodasCategorias(listOf("Comida", "Saúde"), null).categorias.isEmpty())
        assertTrue(c.comCategoria("Comida", null).categorias.keys == setOf("Saúde"))
    }
}
