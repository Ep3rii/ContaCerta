package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidacaoLancamentoTest {
    private val valido =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = LocalDate(2026, 3, 10),
            contaId = Fabrica.nubank.id,
            descricao = "Supermercado",
            categoriaId = Fabrica.alimentacao.id,
            subcategoriaId = Fabrica.mercado.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "487,30",
        )

    private fun validar(f: FormularioLancamento) = ValidacaoLancamento.validar(f, Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)

    @Test
    fun `formulario valido nao tem erros`() {
        assertTrue(validar(valido).isEmpty())
    }

    @Test
    fun `campos obrigatorios (FR-002)`() {
        val erros =
            validar(
                valido.copy(
                    data = null,
                    descricao = "  ",
                    valorTexto = "",
                    contaId = null,
                    categoriaId = null,
                    grupoId = null,
                ),
            )
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.DATA])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.DESCRICAO])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.VALOR])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.CONTA])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.CATEGORIA])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.GRUPO])
    }

    @Test
    fun `valor zero, invalido ou acima do limite`() {
        assertEquals(ErroCampo.VALOR_ZERO, validar(valido.copy(valorTexto = "0,00"))[CampoLancamento.VALOR])
        assertEquals(ErroCampo.VALOR_INVALIDO, validar(valido.copy(valorTexto = "12,3,4"))[CampoLancamento.VALOR])
        assertEquals(
            ErroCampo.VALOR_ACIMA_LIMITE,
            validar(valido.copy(valorTexto = "1.000.000.000,00"))[CampoLancamento.VALOR],
        )
        assertTrue(validar(valido.copy(valorTexto = "999.999.999,99")).isEmpty())
        assertEquals(ErroCampo.VALOR_ACIMA_LIMITE, validar(valido.copy(valorTexto = "9".repeat(25)))[CampoLancamento.VALOR])
    }

    @Test
    fun `descricao e observacao longas demais`() {
        assertEquals(
            ErroCampo.TEXTO_LONGO,
            validar(valido.copy(descricao = "x".repeat(141)))[CampoLancamento.DESCRICAO],
        )
        assertTrue(validar(valido.copy(descricao = "x".repeat(140))).isEmpty())
        assertEquals(
            ErroCampo.TEXTO_LONGO,
            validar(valido.copy(observacao = "x".repeat(501)))[CampoLancamento.OBSERVACAO],
        )
    }

    @Test
    fun `conta arquivada nao pode receber lancamento`() {
        assertEquals(
            ErroCampo.CONTA_ARQUIVADA,
            validar(valido.copy(contaId = Fabrica.antiga.id))[CampoLancamento.CONTA],
        )
    }

    @Test
    fun `transferencia exige destino diferente da origem`() {
        val t =
            valido.copy(
                tipo = TipoLancamento.TRANSFERENCIA,
                contaId = Fabrica.inter.id,
                categoriaId = Fabrica.transfSaida.id,
                subcategoriaId = null,
                grupoId = Fabrica.transferencia.id,
            )
        assertEquals(ErroCampo.OBRIGATORIO, validar(t)[CampoLancamento.CONTA_DESTINO])
        assertEquals(
            ErroCampo.MESMA_CONTA,
            validar(t.copy(contaDestinoId = Fabrica.inter.id))[CampoLancamento.CONTA_DESTINO],
        )
        assertTrue(validar(t.copy(contaDestinoId = Fabrica.bb.id)).isEmpty())
    }

    @Test
    fun `subcategoria precisa ser da categoria escolhida`() {
        assertEquals(
            ErroCampo.SUBCATEGORIA_INVALIDA,
            validar(valido.copy(subcategoriaId = Fabrica.salario.id))[CampoLancamento.SUBCATEGORIA],
        )
    }

    @Test
    fun `categoria incompativel com o tipo (FR-014a)`() {
        assertEquals(
            ErroCampo.CATEGORIA_INCOMPATIVEL,
            validar(valido.copy(categoriaId = Fabrica.receitas.id, subcategoriaId = null))[CampoLancamento.CATEGORIA],
        )
    }

    @Test
    fun `categorias compativeis por tipo de lancamento`() {
        fun nomes(t: TipoLancamento) = CategoriasCompativeis.filtrar(t, Fabrica.categorias).map { it.nome }
        assertEquals(listOf("Alimentação", "Não Classificado"), nomes(TipoLancamento.SAIDA))
        assertEquals(listOf("Receitas", "Não Classificado"), nomes(TipoLancamento.ENTRADA))
        assertEquals(listOf("TRANSF ENTRADA", "TRANSF SAIDA"), nomes(TipoLancamento.TRANSFERENCIA))
        assertTrue(CategoriasCompativeis.compativel(TipoLancamento.SAIDA, TipoCategoria.AMBOS))
    }

    @Test
    fun `categorias arquivadas nao aparecem no formulario`() {
        val arquivada = Fabrica.alimentacao.copy(id = "x", nome = "Velha", arquivada = true)
        val filtradas = CategoriasCompativeis.filtrar(TipoLancamento.SAIDA, Fabrica.categorias + arquivada)
        assertTrue(filtradas.none { it.id == "x" })
    }
}
