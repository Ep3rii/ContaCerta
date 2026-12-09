package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.sync.CodecSync
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Forma de transação, parcela e cartão passam pelo banco, pela sincronização e pelo backup (spec 006, D6). */
@RunWith(RobolectricTestRunner::class)
class CamposNovosTest {
    private val meta = MetadadosFake(1_000, "a")
    private val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
    private val cadastros = CadastroRepositoryImpl(db, meta)
    private val lancamentos = LancamentoRepositoryImpl(db, meta)

    @After
    fun fechar() = db.close()

    private suspend fun parcela(): Lancamento {
        cadastros.carregarListaSugerida()
        val conta = cadastros.observarContas().first().first { it.nome == "Nubank" }
        cadastros.salvarConta(conta.copy(tipo = TipoConta.CARTAO_CREDITO, diaFechamento = 5, diaVencimento = 12))
        val l =
            Lancamento(
                "p2",
                LocalDate(2026, 4, 10),
                TipoLancamento.SAIDA,
                conta.id,
                descricao = "Geladeira",
                categoriaId = cadastros.observarCategorias().first().first { it.nome == "Moradia" }.id,
                grupoId = cadastros.observarGrupos().first().first { it.nome == "Necessidades" }.id,
                saida = Money(33_33),
                forma = FormaTransacao.CREDITO,
                modalidade = Modalidade.PARCELADO,
                parcelamentoId = "compra",
                parcela = 2,
                parcelas = 3,
            )
        lancamentos.salvar(l)
        return l
    }

    @Test
    fun `campos novos voltam iguais do banco, da sincronizacao e do backup`() =
        runTest {
            val l = parcela()
            assertEquals(l, lancamentos.obter("p2"))
            val conta = cadastros.observarContas().first().first { it.id == l.contaId }
            assertEquals(Triple(TipoConta.CARTAO_CREDITO, 5, 12), Triple(conta.tipo, conta.diaFechamento, conta.diaVencimento))
            val entidade = db.lancamentoDao().obter("p2")!!
            assertEquals(entidade.copy(dirty = false, serverRevision = 1), CodecSync.lancamento(CodecSync.json(entidade).comRevision()))
            val contaEntidade = db.contaDao().obter(l.contaId)!!
            assertEquals(
                contaEntidade.copy(dirty = false, serverRevision = 1),
                CodecSync.conta(CodecSync.json(contaEntidade).comRevision()),
            )
            val backup = ByteArrayOutputStream().also { BackupWriter(db, "teste").gerar(it, null) }.toByteArray()
            val lido = RestaurarBackup(db, meta).ler(backup.inputStream(), null).conteudo
            assertEquals(Modalidade.PARCELADO.name, lido.lancamentos.single { it.id == "p2" }.modalidade)
            assertEquals(5, lido.contas.single { it.id == l.contaId }.diaFechamento)
        }

    @Test
    fun `registro de versao antiga, sem os campos, fica sem forma nem parcela`() =
        runTest {
            parcela()
            val semCampos =
                JsonObject(
                    CodecSync.json(db.lancamentoDao().obter("p2")!!).comRevision() - listOf("forma", "modalidade", "parcela"),
                )
            val lido = CodecSync.lancamento(semCampos)
            assertNull(lido.forma)
            assertNull(lido.parcela)
            assertEquals(3, lido.parcelas)
        }

    private fun JsonObject.comRevision() = JsonObject(this + ("revision" to JsonPrimitive(1)))
}
