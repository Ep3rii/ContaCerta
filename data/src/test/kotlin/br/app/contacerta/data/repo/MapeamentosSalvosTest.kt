package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.domain.importacao.CampoPlanilha
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.OrdemData
import br.app.contacerta.domain.importacao.SentidoDoValor
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class MapeamentosSalvosTest {
    private val prefs =
        ApplicationProvider.getApplicationContext<android.content.Context>().getSharedPreferences("teste_mapeamentos", 0)
    private val salvos = MapeamentosSalvosPrefs(prefs)

    @Test
    fun `guarda e le o ajuste pela assinatura`() =
        runTest {
            val m =
                MapeamentoManual(
                    linhaCabecalho = 2,
                    colunas = mapOf(0 to CampoPlanilha.DATA, 1 to CampoPlanilha.DESCRICAO, 3 to CampoPlanilha.VALOR),
                    ordem = OrdemData.MES_DIA,
                    positivo = SentidoDoValor.SAIDA,
                    ingles = true,
                    conta = "Cartão",
                )
            assertNull(salvos.obter("date|title|amount"))
            salvos.salvar("date|title|amount", m)
            assertEquals(m, salvos.obter("date|title|amount"))
            salvos.salvar("date|title|amount", m.copy(linhaCabecalho = null, conta = null))
            assertEquals(m.copy(linhaCabecalho = null, conta = null), salvos.obter("date|title|amount"))
        }

    @Test
    fun `ajuste ilegivel e ignorado`() =
        runTest {
            prefs.edit().putString("x", "{\"colunas\":{\"0\":\"NAO_EXISTE\"}}").commit()
            assertNull(salvos.obter("x"))
            assertNull(MapeamentosSalvosPrefs.decodificar("não é json"))
        }
}
