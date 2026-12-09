package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Forma de transação no formulário (spec 006, US2). */
class FormaNoFormularioTest {
    private val repo = LancamentoRepositoryFake()
    private var seq = 0
    private val salvar = SalvarLancamento(repo) { "id${++seq}" }
    private val contexto = ContextoCadastros(Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)
    private val saida =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = LocalDate(2026, 3, 10),
            contaId = Fabrica.nubank.id,
            descricao = "Mercado",
            categoriaId = Fabrica.alimentacao.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "48,73",
        ).comForma(FormaTransacao.DEBITO).comModalidade(Modalidade.AUTOMATICO)

    @Test
    fun `cada forma so aceita as proprias opcoes`() {
        assertEquals(Modalidade.AUTOMATICO, saida.modalidade)
        assertEquals(Modalidade.NA_HORA, saida.comForma(FormaTransacao.CREDITO).modalidade, "crédito não tem automático")
        assertEquals(Modalidade.NA_HORA, saida.comForma(FormaTransacao.BOLETO).comModalidade(Modalidade.AGENDADO).modalidade)
        assertEquals(Modalidade.PARCELADO, saida.comModalidade(Modalidade.PARCELADO).comForma(FormaTransacao.PIX).modalidade)
    }

    @Test
    fun `saida e transferencia gravam a forma, e editar ou duplicar a mantem`() =
        runTest {
            salvar(saida, contexto)
            val id = repo.ativos.value.keys.single()
            assertEquals(FormaTransacao.DEBITO to Modalidade.AUTOMATICO, repo.obter(id)!!.let { it.forma to it.modalidade })
            assertEquals(saida.forma, CarregarFormulario(repo)(id, duplicarCom = LocalDate(2026, 4, 1))!!.forma)
            val transferencia =
                saida.copy(
                    tipo = TipoLancamento.TRANSFERENCIA,
                    contaId = Fabrica.inter.id,
                    contaDestinoId = Fabrica.bb.id,
                    categoriaId = Fabrica.transfSaida.id,
                    grupoId = Fabrica.transferencia.id,
                    subcategoriaId = null,
                ).comForma(FormaTransacao.PIX)
            salvar(transferencia, contexto, id)
            val lados = repo.ativos.value.values
            assertEquals(setOf(FormaTransacao.PIX), lados.map { it.forma }.toSet())
            assertEquals(FormaTransacao.PIX, CarregarFormulario(repo)(lados.first().id)!!.forma)
        }
}
