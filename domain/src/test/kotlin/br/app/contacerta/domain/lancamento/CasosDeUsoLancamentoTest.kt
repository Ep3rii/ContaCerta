package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CasosDeUsoLancamentoTest {
    private val repo = LancamentoRepositoryFake()
    private var seq = 0
    private val salvar = SalvarLancamento(repo) { "id${++seq}" }
    private val contexto = ContextoCadastros(Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)
    private val saida =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = LocalDate(2026, 3, 10),
            contaId = Fabrica.nubank.id,
            descricao = " Supermercado ",
            categoriaId = Fabrica.alimentacao.id,
            subcategoriaId = Fabrica.mercado.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "R$ 487,30",
        )
    private val transferencia =
        FormularioLancamento(
            tipo = TipoLancamento.TRANSFERENCIA,
            data = LocalDate(2026, 3, 10),
            contaId = Fabrica.inter.id,
            contaDestinoId = Fabrica.bb.id,
            descricao = "Reserva",
            categoriaId = Fabrica.transfSaida.id,
            grupoId = Fabrica.transferencia.id,
            valorTexto = "500,00",
        )

    @Test
    fun `salva saida simples com valor em centavos e descricao aparada`() =
        runTest {
            assertIs<ResultadoSalvar.Sucesso>(salvar(saida, contexto))
            val l = repo.ativos.value.values.single()
            assertEquals(Money(48_730), l.saida)
            assertEquals(Money.ZERO, l.entrada)
            assertEquals("Supermercado", l.descricao)
            assertEquals(OrigemLancamento.MANUAL, l.origem)
        }

    @Test
    fun `lancamento novo simples pode ser desfeito pelo id dele (spec 019, O5)`() =
        runTest {
            val r = assertIs<ResultadoSalvar.Sucesso>(salvar(saida, contexto))
            assertEquals(repo.ativos.value.values.single().id, r.desfazer)
        }

    @Test
    fun `transferencia nova pode ser desfeita pelo id de um dos lados`() =
        runTest {
            val r = assertIs<ResultadoSalvar.Sucesso>(salvar(transferencia, contexto))
            assertTrue(r.desfazer in repo.ativos.value.keys)
        }

    @Test
    fun `edicao, repeticao e parcelas nao oferecem desfazer`() =
        runTest {
            salvar(saida, contexto)
            val id = repo.ativos.value.keys.single()
            assertNull(assertIs<ResultadoSalvar.Sucesso>(salvar(saida, contexto, idEditado = id)).desfazer)
            assertNull(assertIs<ResultadoSalvar.Sucesso>(salvar(saida.copy(repetir = true), contexto)).desfazer)
            val parcelada = saida.copy(parcelasTexto = "3").comForma(FormaTransacao.CREDITO).comModalidade(Modalidade.PARCELADO)
            assertNull(assertIs<ResultadoSalvar.Sucesso>(salvar(parcelada, contexto)).desfazer)
        }

    @Test
    fun `formulario invalido nao grava`() =
        runTest {
            val r = salvar(saida.copy(valorTexto = "0"), contexto)
            assertIs<ResultadoSalvar.Invalido>(r)
            assertTrue(repo.ativos.value.isEmpty())
        }

    @Test
    fun `transferencia vira dois lados ligados com categorias da planilha (FR-001a)`() =
        runTest {
            salvar(transferencia, contexto)
            val lados = repo.ativos.value.values.toList()
            assertEquals(2, lados.size)
            assertEquals(1, lados.map { it.transferenciaId }.toSet().size)
            val s = lados.single { it.transfSaida.isPositive }
            val e = lados.single { it.transfEntrada.isPositive }
            assertEquals(Fabrica.inter.id, s.contaId)
            assertEquals(Fabrica.bb.id, s.contaVinculadaId)
            assertEquals(Fabrica.transfSaida.id, s.categoriaId)
            assertEquals(Fabrica.bb.id, e.contaId)
            assertEquals(Fabrica.inter.id, e.contaVinculadaId)
            assertEquals(Fabrica.transfEntrada.id, e.categoriaId)
            assertEquals(Money(500_00), e.transfEntrada)
        }

    @Test
    fun `editar transferencia mantem os ids dos dois lados`() =
        runTest {
            salvar(transferencia, contexto)
            val idsAntes = repo.ativos.value.keys
            val umLado = idsAntes.first()
            salvar(transferencia.copy(valorTexto = "600,00"), contexto, idEditado = umLado)
            assertEquals(idsAntes, repo.ativos.value.keys)
            assertTrue(repo.ativos.value.values.all { (it.transfEntrada + it.transfSaida) == Money(600_00) })
        }

    @Test
    fun `transformar transferencia em saida exclui o par e cria um registro novo`() =
        runTest {
            salvar(transferencia, contexto)
            val umLado = repo.ativos.value.keys.first()
            salvar(saida, contexto, idEditado = umLado)
            val l = repo.ativos.value.values.single()
            assertNull(l.transferenciaId)
            assertEquals(Money(48_730), l.saida)
        }

    @Test
    fun `transformar saida em transferencia exclui a saida`() =
        runTest {
            salvar(saida, contexto)
            val id = repo.ativos.value.keys.single()
            salvar(transferencia, contexto, idEditado = id)
            assertEquals(2, repo.ativos.value.size)
            assertTrue(id !in repo.ativos.value)
        }

    @Test
    fun `editar lancamento importado preserva origem e importacao`() =
        runTest {
            val importado =
                Fabrica.lancamento(
                    id = "imp",
                    saida = 10_00,
                ).copy(origem = OrigemLancamento.IMPORTACAO, importacaoId = "i1")
            repo.salvar(importado)
            salvar(saida, contexto, idEditado = "imp")
            val l = repo.ativos.value.getValue("imp")
            assertEquals(OrigemLancamento.IMPORTACAO, l.origem)
            assertEquals("i1", l.importacaoId)
        }

    @Test
    fun `falha ao trocar o tipo na edicao mantem o original (C2)`() =
        runTest {
            salvar(transferencia, contexto)
            val antes = repo.ativos.value
            repo.falharGravacao = true
            assertIs<ResultadoSalvar.FalhaGravacao>(salvar(saida, contexto, idEditado = antes.keys.first()))
            assertEquals(antes, repo.ativos.value)
        }

    @Test
    fun `transferencia importada de recebimento e editada no proprio registro (C3)`() =
        runTest {
            val recebimento =
                Fabrica.lancamento(
                    id = "r",
                    conta = Fabrica.bb,
                    entrada = 250_00,
                    categoria = Fabrica.transfEntrada,
                    tipo = TipoLancamento.TRANSFERENCIA,
                )
            repo.salvar(
                recebimento.copy(
                    ehTransferencia = true,
                    contaVinculadaId = Fabrica.inter.id,
                    origem = OrigemLancamento.IMPORTACAO,
                    importacaoId = "i1",
                ),
            )
            val f = CarregarFormulario(repo)("r")!!
            assertEquals(Fabrica.inter.id, f.contaId)
            assertEquals(Fabrica.bb.id, f.contaDestinoId)
            assertEquals("250,00", f.valorTexto)
            salvar(f.copy(valorTexto = "300,00", categoriaId = Fabrica.transfEntrada.id), contexto, idEditado = "r")
            val l = repo.ativos.value.values.single()
            assertEquals("r", l.id)
            assertEquals(Fabrica.bb.id, l.contaId)
            assertEquals(Fabrica.inter.id, l.contaVinculadaId)
            assertEquals(Money(300_00), l.entrada)
            assertEquals(Money.ZERO, l.transfEntrada + l.transfSaida + l.saida)
            assertEquals(OrigemLancamento.IMPORTACAO, l.origem)
        }

    @Test
    fun `transferencia importada com duas colunas nao abre no formulario`() =
        runTest {
            val duasColunas = Fabrica.lancamento(id = "d", entrada = 1, transfEntrada = 1, tipo = TipoLancamento.TRANSFERENCIA)
            repo.salvar(duasColunas.copy(ehTransferencia = true))
            assertNull(CarregarFormulario(repo)("d"))
        }

    @Test
    fun `falha de gravacao e reportada sem lancar excecao`() =
        runTest {
            repo.falharGravacao = true
            assertIs<ResultadoSalvar.FalhaGravacao>(salvar(saida, contexto))
        }

    @Test
    fun `excluir e desfazer`() =
        runTest {
            salvar(transferencia, contexto)
            val excluidos = ExcluirLancamento(repo)(repo.ativos.value.keys.first())
            assertEquals(2, excluidos.size)
            assertTrue(repo.ativos.value.isEmpty())
            DesfazerExclusao(repo)(excluidos)
            assertEquals(2, repo.ativos.value.size)
        }

    @Test
    fun `carregar para editar e para duplicar com a data de hoje`() =
        runTest {
            salvar(saida, contexto)
            val id = repo.ativos.value.keys.single()
            val editar = CarregarFormulario(repo)(id)!!
            assertEquals(LocalDate(2026, 3, 10), editar.data)
            assertEquals("487,30", editar.valorTexto)
            assertEquals(Fabrica.mercado.id, editar.subcategoriaId)
            val hoje = LocalDate(2026, 12, 4)
            assertEquals(hoje, CarregarFormulario(repo)(id, duplicarCom = hoje)!!.data)
        }

    @Test
    fun `carregar transferencia monta origem e destino`() =
        runTest {
            salvar(transferencia, contexto)
            val ladoEntrada = repo.ativos.value.values.single { it.transfEntrada.isPositive }
            val f = CarregarFormulario(repo)(ladoEntrada.id)!!
            assertEquals(TipoLancamento.TRANSFERENCIA, f.tipo)
            assertEquals(Fabrica.inter.id, f.contaId)
            assertEquals(Fabrica.bb.id, f.contaDestinoId)
            assertEquals("500,00", f.valorTexto)
        }

    @Test
    fun `lancamento misto ou inexistente nao abre no formulario`() =
        runTest {
            repo.salvar(Fabrica.lancamento(id = "m", entrada = 1, saida = 1, tipo = TipoLancamento.MISTO))
            assertNull(CarregarFormulario(repo)("m"))
            assertNull(CarregarFormulario(repo)("nao-existe"))
        }

    @Test
    fun `transferencia importada simples abre como transferencia`() =
        runTest {
            repo.salvar(
                Fabrica.lancamento(
                    id = "t",
                    transfEntrada = 300_00,
                    categoria = Fabrica.transfEntrada,
                    tipo = TipoLancamento.TRANSFERENCIA,
                )
                    .copy(ehTransferencia = true),
            )
            val f = CarregarFormulario(repo)("t")!!
            assertEquals(TipoLancamento.TRANSFERENCIA, f.tipo)
            assertEquals("300,00", f.valorTexto)
        }
}
