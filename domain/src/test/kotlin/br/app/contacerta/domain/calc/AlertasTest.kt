package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals

/** T121 — regra A1: ordem e conteúdo dos alertas, mensagem neutra, D5 e ausência de alertas de meta sem receitas. */
class AlertasTest {
    private val grupos =
        listOf(
            Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES),
            Grupo("des", "Desejos", FaixaRegra.DESEJOS),
            Grupo("fut", "Futuro financeiro", FaixaRegra.FUTURO),
        )

    private fun resumo(
        receitas: Long,
        despesas: Long,
    ) = Resumo(Money(receitas), Money(despesas), Money(receitas - despesas), Money.ZERO, 1)

    private fun regra(
        receitas: Long,
        porGrupo: Map<String, Long>,
    ) = Regra503020.calcular(Money(receitas), porGrupo.mapValues { Money(it.value) }, grupos, ConfigUsuario())

    private val categorias =
        listOf(TotalCategoria("mor", "Moradia", Money(5_000_00)), TotalCategoria("ali", "Alimentação", Money(3_000_00)))

    @Test
    fun `cenario do quickstart gera os alertas na ordem`() {
        val a =
            Alertas.gerar(
                resumo(10_000_00, 9_000_00),
                regra(10_000_00, mapOf("nec" to 6_000_00, "des" to 2_000_00, "fut" to 1_000_00)),
                categorias,
            )
        assertEquals(
            listOf(
                Alerta.Sobrou(Money(1_000_00)),
                Alerta.MaiorCategoria("Moradia", Money(5_000_00), Money(8_000_00)),
                Alerta.FuturoAbaixo(Money(1_000_00), Money(10_000_00), 20),
                Alerta.NecessidadesAcima(Money(6_000_00), Money(10_000_00), 50),
            ),
            a,
        )
    }

    @Test
    fun `gastou a mais com a diferenca`() {
        val a = Alertas.gerar(resumo(1_000_00, 1_250_00), regra(1_000_00, mapOf("fut" to 300_00, "nec" to 400_00)), categorias)
        assertEquals(Alerta.GastouAMais(Money(250_00)), a.first())
        assertEquals(2, a.size, "Futuro e Necessidades dentro da meta não geram alerta")
    }

    @Test
    fun `sem receitas e com despesas mostra o total gasto (D5) e nenhum alerta de meta`() {
        val a = Alertas.gerar(resumo(0, 700_00), regra(0, mapOf("nec" to 700_00)), categorias)
        assertEquals(listOf(Alerta.GastouAMais(Money(700_00)), Alerta.MaiorCategoria("Moradia", Money(5_000_00), Money(8_000_00))), a)
    }

    @Test
    fun `sem movimento a mensagem e neutra`() {
        assertEquals(listOf(Alerta.Neutro), Alertas.gerar(Resumo.VAZIO, regra(0, emptyMap()), emptyList()))
    }

    @Test
    fun `receitas iguais as despesas sobra zero`() {
        val a = Alertas.gerar(resumo(500_00, 500_00), regra(500_00, mapOf("fut" to 100_00)), emptyList())
        assertEquals(Alerta.Sobrou(Money.ZERO), a.first())
    }
}
