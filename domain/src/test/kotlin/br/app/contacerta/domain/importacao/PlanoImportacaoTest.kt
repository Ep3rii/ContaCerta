package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** T087 — plano de importação: duplicados (I3), modos, cadastros novos (I2, U1) e resumo (FR-023). */
class PlanoImportacaoTest {
    private val nubank = Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco")
    private val necessidades = Grupo("g-nec", "Necessidades", FaixaRegra.NECESSIDADES)
    private val alimentacao = Categoria("c-ali", "Alimentação", TipoCategoria.DESPESA)
    private val mercado = Subcategoria("s-mer", "c-ali", "Mercado")
    private val vazio = EstadoAtual(emptyList(), emptyList(), emptyList(), emptyList(), emptySet())
    private val atual = EstadoAtual(listOf(nubank), listOf(necessidades), listOf(alimentacao), listOf(mercado), emptySet())

    private fun ids(): () -> String {
        var n = 0
        return { "id${n++}" }
    }

    private fun linha(
        descricao: String,
        saida: Long = 0,
        entrada: Long = 0,
        conta: String = "Nubank",
        categoria: String = "Alimentação",
        sub: String = "",
        grupo: String = "Necessidades",
        te: Long = 0,
        ts: Long = 0,
        vinculada: String = "",
        data: LocalDate = LocalDate(2026, 3, 10),
    ) = ResultadoLinha.Valida(
        LinhaImportada(data, conta, descricao, categoria, sub, Money(entrada), Money(saida), Money(te), Money(ts), vinculada, grupo),
    )

    private fun leitura(vararg resultados: ResultadoLinha) =
        LeituraPlanilha().apply {
            lerAba("Lançamentos")
            ignorarAba("Resumo")
            resultados.forEach { registrar(it) }
        }

    @Test
    fun `resumo conta abas, ignoradas e motivos`() {
        val plano =
            leitura(
                linha("Mercado", saida = 100_00),
                ResultadoLinha.SemData,
                ResultadoLinha.SemData,
                ResultadoLinha.SemValor,
                ResultadoLinha.Invalida,
                ResultadoLinha.Vazia,
            ).montar("planilha.xlsx", ModoImportacao.ACRESCENTAR, atual, "imp", novoId = ids())
        val r = plano.resumo
        assertEquals(listOf("Lançamentos"), r.abasLidas)
        assertEquals(listOf("Resumo"), r.abasIgnoradas)
        assertEquals(1, r.importados)
        assertEquals(2, r.semData)
        assertEquals(1, r.semValor)
        assertEquals(1, r.invalidas)
        assertEquals(0, r.duplicados)
        assertTrue(r.contasCriadas.isEmpty() && r.categoriasCriadas.isEmpty() && r.gruposCriados.isEmpty())
    }

    @Test
    fun `reaproveita cadastros pelo nome normalizado e marca a origem`() {
        val plano =
            leitura(linha("Feira", saida = 50_00, conta = " NUBANK", categoria = "alimentacao", sub = "MERCADO", grupo = "necessidades"))
                .montar("a.csv", ModoImportacao.ACRESCENTAR, atual, "imp", novoId = ids())
        val l = plano.lancamentos.single()
        assertEquals("nubank", l.contaId)
        assertEquals("c-ali", l.categoriaId)
        assertEquals("s-mer", l.subcategoriaId)
        assertEquals("g-nec", l.grupoId)
        assertEquals(OrigemLancamento.IMPORTACAO, l.origem)
        assertEquals("imp", l.importacaoId)
        assertEquals(TipoLancamento.SAIDA, l.tipo)
        assertTrue(plano.novasContas.isEmpty() && plano.novasCategorias.isEmpty() && plano.novasSubcategorias.isEmpty())
    }

    @Test
    fun `cria cadastros que faltam uma vez so, com tipo e faixa`() {
        val plano =
            leitura(
                linha("Salário", entrada = 1_000_00, conta = "Inter", categoria = "Receitas", grupo = "Receita"),
                linha("Bônus", entrada = 500_00, conta = "inter", categoria = "receitas", grupo = "RECEITA"),
                linha("Reserva", ts = 200_00, conta = "Inter", categoria = "TRANSF SAIDA", grupo = "Transferência", vinculada = "Caixinha"),
                linha("Dívida", saida = 10_00, categoria = "Empréstimo", sub = "Parcela", grupo = "Dívida"),
            ).montar("a.xlsx", ModoImportacao.ACRESCENTAR, vazio, "imp", novoId = ids())
        val r = plano.resumo
        assertEquals(listOf("Inter", "Caixinha", "Nubank"), r.contasCriadas)
        assertEquals(listOf("Receitas", "TRANSF SAIDA", "Empréstimo"), r.categoriasCriadas)
        assertEquals(listOf("Parcela"), r.subcategoriasCriadas)
        assertEquals(listOf("Receita", "Transferência", "Dívida"), r.gruposCriados)
        val categorias = plano.novasCategorias.associateBy { it.nome }
        assertEquals(TipoCategoria.AMBOS, categorias.getValue("Receitas").tipo)
        assertEquals(TipoCategoria.TRANSFERENCIA, categorias.getValue("TRANSF SAIDA").tipo)
        assertEquals(FaixaRegra.NECESSIDADES, plano.novosGrupos.single { it.nome == "Dívida" }.faixa)
        assertEquals(FaixaRegra.NENHUMA, plano.novosGrupos.single { it.nome == "Receita" }.faixa)
        val transf = plano.lancamentos.single { it.descricao == "Reserva" }
        assertTrue(transf.ehTransferencia)
        assertEquals(TipoLancamento.TRANSFERENCIA, transf.tipo)
        assertEquals(plano.novasContas.single { it.nome == "Caixinha" }.id, transf.contaVinculadaId)
        assertEquals(plano.novasContas.map { it.ordem }, listOf(0, 1, 2))
    }

    @Test
    fun `acrescentar ignora duplicados do banco e do proprio arquivo`() {
        val noBanco =
            DedupeKey.gerar(LocalDate(2026, 3, 10), "Nubank", "Mercado", Money.ZERO, Money(100_00), Money.ZERO, Money.ZERO)
        val plano =
            leitura(
                linha("MERCADO", saida = 100_00),
                linha("Padaria", saida = 20_00),
                linha("padaria", saida = 20_00),
                linha("Padaria", saida = 20_01),
            ).montar("a.csv", ModoImportacao.ACRESCENTAR, atual.copy(chaves = setOf(noBanco)), "imp", novoId = ids())
        assertEquals(2, plano.resumo.duplicados)
        assertEquals(listOf("Padaria", "Padaria"), plano.lancamentos.map { it.descricao })
        assertEquals(listOf(Money(20_00), Money(20_01)), plano.lancamentos.map { it.saida })
    }

    @Test
    fun `substituir nao considera duplicados`() {
        val noBanco =
            DedupeKey.gerar(LocalDate(2026, 3, 10), "Nubank", "Mercado", Money.ZERO, Money(100_00), Money.ZERO, Money.ZERO)
        val plano =
            leitura(linha("Mercado", saida = 100_00), linha("Mercado", saida = 100_00))
                .montar("a.csv", ModoImportacao.SUBSTITUIR, atual.copy(chaves = setOf(noBanco)), "imp", novoId = ids())
        assertEquals(0, plano.resumo.duplicados)
        assertEquals(2, plano.resumo.importados)
        assertEquals(ModoImportacao.SUBSTITUIR, plano.modo)
    }

    @Test
    fun `sem abas validas o resumo avisa`() {
        val plano =
            LeituraPlanilha().apply {
                ignorarAba("Resumo")
            }.montar("x.xlsx", ModoImportacao.ACRESCENTAR, vazio, "imp", novoId = ids())
        assertTrue(plano.resumo.semAbasValidas)
        assertTrue(plano.lancamentos.isEmpty())
    }

    @Test
    fun `misto quando entrada e saida estao preenchidas`() {
        val l =
            leitura(
                linha("Ajuste", entrada = 5_00, saida = 7_00),
            ).montar("a", ModoImportacao.ACRESCENTAR, atual, "imp", novoId = ids()).lancamentos.single()
        assertEquals(TipoLancamento.MISTO, l.tipo)
    }
}
