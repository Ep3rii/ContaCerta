package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Spec 005, US1: trocar o tipo não deixa a regra do tipo anterior. */
class TrocaDeTipoTest {
    private val grupos = listOf(Fabrica.necessidades, Fabrica.transferencia, Fabrica.receita)
    private val saida = FormularioLancamento(categoriaId = Fabrica.alimentacao.id, grupoId = Fabrica.necessidades.id)

    private fun trocar(
        form: FormularioLancamento,
        tipo: TipoLancamento,
    ): FormularioLancamento = TrocaDeTipo.aplicar(form, tipo, Fabrica.categorias, grupos)

    @Test
    fun `mesmo tipo mantem o formulario`() {
        assertEquals(saida, trocar(saida, TipoLancamento.SAIDA))
    }

    @Test
    fun `entrada usa o grupo Receita e limpa a categoria incompativel`() {
        val entrada = trocar(saida, TipoLancamento.ENTRADA)
        assertNull(entrada.categoriaId)
        assertEquals(Fabrica.receita.id, entrada.grupoId)
    }

    @Test
    fun `voltar para saida pede a regra de novo, mesmo com categoria que serve aos dois`() {
        val entrada = trocar(saida.copy(categoriaId = Fabrica.naoClassificado.id), TipoLancamento.ENTRADA)
        assertEquals(Fabrica.naoClassificado.id, entrada.categoriaId)
        assertNull(trocar(entrada, TipoLancamento.SAIDA).grupoId)
    }

    @Test
    fun `transferencia ja vem com a categoria e o grupo dela`() {
        val t = trocar(saida, TipoLancamento.TRANSFERENCIA)
        assertEquals(Fabrica.transfSaida.id, t.categoriaId)
        assertEquals(Fabrica.transferencia.id, t.grupoId)
    }
}
