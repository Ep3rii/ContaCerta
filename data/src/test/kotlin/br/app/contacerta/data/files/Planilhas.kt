package br.app.contacerta.data.files

import br.app.contacerta.domain.exportacao.LinhaExportacao
import br.app.contacerta.domain.importacao.EstadoAtual
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import java.io.File

/** Utilitários dos testes de leitura e escrita de planilhas. */
object Planilhas {
    val vazio = EstadoAtual(emptyList(), emptyList(), emptyList(), emptyList(), emptySet())

    /** Arquivo de `src/test/resources/fixtures`. */
    fun fixture(nome: String): File = File(requireNotNull(Planilhas::class.java.getResource("/fixtures/$nome")) { "fixture $nome" }.toURI())

    /** Lê o [arquivo] inteiro e monta o plano sobre um aparelho vazio, no modo acrescentar. */
    fun plano(
        arquivo: File,
        nome: String = arquivo.name,
        atual: EstadoAtual = vazio,
        modo: ModoImportacao = ModoImportacao.ACRESCENTAR,
    ): PlanoImportacao =
        runBlocking {
            LeitorPlanilha.abrir(arquivo, nome).use { lerPlanilha(it) }
        }.let { leitura ->
            var n = 0
            leitura.montar(nome, modo, atual, "imp") { "id${n++}" }
        }

    /** Lançamento com os nomes dos cadastros, para comparar sem depender dos ids gerados. */
    data class Visto(
        val data: LocalDate,
        val conta: String,
        val descricao: String,
        val categoria: String,
        val subcategoria: String,
        val grupo: String,
        val entrada: Long,
        val saida: Long,
        val transfEntrada: Long,
        val transfSaida: Long,
        val contaVinculada: String,
    )

    fun vistos(plano: PlanoImportacao): List<Visto> {
        val contas = plano.novasContas.associate { it.id to it.nome }
        val categorias = plano.novasCategorias.associate { it.id to it.nome }
        val subs = plano.novasSubcategorias.associate { it.id to it.nome }
        val grupos = plano.novosGrupos.associate { it.id to it.nome }
        return plano.lancamentos.map { l: Lancamento ->
            Visto(
                l.data,
                contas.getValue(l.contaId),
                l.descricao,
                categorias.getValue(l.categoriaId),
                l.subcategoriaId?.let { subs.getValue(it) }.orEmpty(),
                grupos.getValue(l.grupoId),
                l.entrada.cents,
                l.saida.cents,
                l.transfEntrada.cents,
                l.transfSaida.cents,
                l.contaVinculadaId?.let { contas.getValue(it) }.orEmpty(),
            )
        }
    }

    /** Lançamentos esperados da aba "Lançamentos" das fixtures `importacao-*` (scripts/gerar-fixtures.mjs). */
    val esperadosLancamentos =
        listOf(
            Visto(LocalDate(2026, 1, 5), "Banco do Brasil", "Salário janeiro", "Receitas", "Salário", "Receita", 850_000, 0, 0, 0, ""),
            Visto(
                LocalDate(2026, 1, 6),
                "Nubank",
                "Supermercado Pão de Açúcar",
                "Alimentação",
                "Mercado",
                "Necessidades",
                0,
                48_730,
                0,
                0,
                "",
            ),
            Visto(LocalDate(2026, 1, 10), "Nubank", "Farmácia", "Saúde", "", "Necessidades", 0, 4_590, 0, 0, ""),
            Visto(
                LocalDate(2026, 1, 15),
                "Itaú",
                "Transferência para Nubank",
                "TRANSF SAIDA",
                "",
                "Transferência",
                0,
                0,
                0,
                100_000,
                "Nubank",
            ),
            Visto(
                LocalDate(2026, 1, 15),
                "Nubank",
                "Transferência do Itaú",
                "TRANSF ENTRADA",
                "",
                "Transferência",
                0,
                0,
                100_000,
                0,
                "Itaú",
            ),
            Visto(LocalDate(2026, 1, 20), "Nubank", "Ajuste", "Despesas Gerais", "", "A classificar", 500, 700, 0, 0, ""),
            Visto(LocalDate(2026, 1, 23), "Nubank", "Estorno", "Alimentação", "", "Necessidades", 0, 18_762, 0, 0, ""),
            Visto(LocalDate(2026, 1, 24), "Nubank", "Duplicada", "Alimentação", "", "Necessidades", 0, 2_000, 0, 0, ""),
            Visto(LocalDate(2026, 2, 1), "Nubank", "Cinema", "Lazer e Bem-estar", "", "desejos", 0, 5_000, 0, 0, ""),
        )

    /** Linhas da aba "Carteira" (sem coluna Conta: conta = nome da aba). */
    val esperadosCarteira =
        listOf(
            Visto(LocalDate(2026, 2, 3), "Carteira", "Pipoca", "Alimentação", "", "A classificar", 0, 1_250, 0, 0, ""),
            Visto(LocalDate(2026, 2, 4), "Carteira", "(sem descrição)", "Alimentação", "", "A classificar", 0, 300, 0, 0, ""),
        )

    /**
     * Linha da aba "Resumo": título na linha 1 e cabeçalho na linha 3. Até a spec 009 ela era ignorada; agora o
     * cabeçalho é procurado nas 20 primeiras linhas e a linha é lida (conta = nome da aba).
     */
    val esperadosResumo =
        listOf(Visto(LocalDate(2026, 1, 1), "Resumo", "Não deve ser lido", "Não Classificado", "", "A classificar", 0, 100, 0, 0, ""))

    /** [quantidade] linhas de exportação variadas, para os testes de volume e de ida e volta. */
    fun linhasGeradas(quantidade: Int): Sequence<LinhaExportacao> =
        (0 until quantidade).asSequence().map { i ->
            LinhaExportacao(
                data = LocalDate(2020, 1, 1).plus(DatePeriod(days = i % 2_000)),
                conta = "Conta ${i % 7}",
                descricao = "Lançamento nº $i; \"teste\"",
                categoria = "Categoria ${i % 13}",
                subcategoria = if (i % 3 == 0) "Sub ${i % 5}" else "",
                entrada = if (i % 2 == 0) Money(i * 101L + 1) else Money.ZERO,
                saida = if (i % 2 == 1) Money(i * 37L + 5) else Money.ZERO,
                transfEntrada = Money.ZERO,
                transfSaida = Money.ZERO,
                contaVinculada = "",
                grupo = "Grupo ${i % 4}",
            )
        }
}
