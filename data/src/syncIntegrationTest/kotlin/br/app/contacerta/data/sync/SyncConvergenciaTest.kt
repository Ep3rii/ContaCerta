package br.app.contacerta.data.sync

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * T134 — integração contra o Supabase local (`npx supabase start`): dois aparelhos na mesma conta, 100 ciclos
 * com edição offline, conflito, exclusão e reconexão, conferindo as invariantes de contracts/sync-protocol.md
 * (SC-007) e o tempo de propagação (SC-006). Roda só com `./gradlew :data:syncIntegrationTest`.
 * O aparelho A entra pelo código de 6 dígitos (lido do Mailpit local); o B, por senha criada pela API admin.
 */
@RunWith(RobolectricTestRunner::class)
class SyncConvergenciaTest {
    private val url = System.getProperty("supabase.url") ?: "http://127.0.0.1:54321"
    private val anon = System.getProperty("supabase.anon").orEmpty()
    private val servico = System.getProperty("supabase.service").orEmpty()
    private val mailpit = System.getProperty("supabase.mailpit") ?: "http://127.0.0.1:54324"
    private val email = "convergencia-${UUID.randomUUID().toString().take(8)}@example.com"
    private val senha = UUID.randomUUID().toString()
    private val aparelhos = mutableListOf<Aparelho>()

    inner class Aparelho(
        nome: String,
    ) {
        val meta =
            object : MetadadosEscrita {
                override fun agora() = System.currentTimeMillis()

                override suspend fun deviceId() = nome
            }
        val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        val nuvem = NuvemSupabase(ConfigNuvem(url, anon, ""), MemorySessionManager())
        val provedor = SupabaseProvedorAuth(nuvem)
        val cadastros = CadastroRepositoryImpl(db, meta)
        val lancamentos = LancamentoRepositoryImpl(db, meta)
        val sync = SyncEngine(db, RemotoSupabase(nuvem), meta)
        val vistosExcluidos = mutableSetOf<String>()

        suspend fun ciclo() = assertEquals(ResultadoSync.Sucesso, sync.sincronizar(), "ciclo de sincronização")

        suspend fun ativos() = lancamentos.observarTodos().first().associateBy { it.id }

        suspend fun contas() = cadastros.observarContas().first()
    }

    @After
    fun fechar() = aparelhos.forEach { it.db.close() }

    // ------------------------------------------------------------------ apoio HTTP (admin e Mailpit)

    private fun http(
        metodo: String,
        endereco: String,
        corpo: String? = null,
        cabecalhos: Map<String, String> = emptyMap(),
    ): String {
        val c = URI(endereco).toURL().openConnection() as HttpURLConnection
        c.requestMethod = metodo
        cabecalhos.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (corpo != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(corpo.toByteArray()) }
        }
        val status = c.responseCode
        val texto = (if (status < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
        check(status < 400) { "HTTP $status em $metodo $endereco" }
        return texto
    }

    private fun criarUsuario() {
        http(
            "POST",
            "$url/auth/v1/admin/users",
            """{"email":"$email","password":"$senha","email_confirm":true}""",
            mapOf("apikey" to servico, "Authorization" to "Bearer $servico"),
        )
    }

    private suspend fun codigoDoEmail(): String {
        repeat(TENTATIVAS_EMAIL) {
            val lista = Json.parseToJsonElement(http("GET", "$mailpit/api/v1/search?query=to:$email")).jsonObject
            val id = lista["messages"]?.jsonArray?.firstOrNull()?.jsonObject?.get("ID")?.jsonPrimitive?.content
            if (id != null) {
                val texto = Json.parseToJsonElement(http("GET", "$mailpit/api/v1/message/$id")).jsonObject["Text"]!!.jsonPrimitive.content
                return Regex("""\b(\d{6})\b""").find(texto)!!.groupValues[1]
            }
            delay(ESPERA_EMAIL_MS)
        }
        error("e-mail com o código não chegou")
    }

    private suspend fun entrar(): Pair<Aparelho, Aparelho> {
        criarUsuario()
        val a = Aparelho("aparelho-a").also { aparelhos += it }
        val b = Aparelho("aparelho-b").also { aparelhos += it }
        a.provedor.enviarCodigo(email)
        a.provedor.verificarCodigo(email, codigoDoEmail())
        b.nuvem.cliente!!.auth.signInWith(Email) {
            this.email = this@SyncConvergenciaTest.email
            password = senha
        }
        // Regra de primeiro login: tudo local é enviado.
        a.db.syncDao().marcarTudoParaEnvio()
        b.db.syncDao().marcarTudoParaEnvio()
        return a to b
    }

    // ------------------------------------------------------------------ cenário

    private suspend fun Aparelho.novo(
        id: String,
        descricao: String,
        centavos: Long,
    ) {
        val conta = contas().first().id
        val categoria = cadastros.observarCategorias().first().first { it.nome == "Alimentação" }.id
        val grupo = cadastros.observarGrupos().first().first { it.nome == "Necessidades" }.id
        lancamentos.salvar(
            Lancamento(id, LocalDate(2026, 3, 10), TipoLancamento.SAIDA, conta, null, descricao, categoria, null, grupo, saida = Money(centavos)),
        )
    }

    @Test
    fun cemCiclosComDoisAparelhosConvergem() =
        runBlocking {
            val (a, b) = entrar()
            // Lista sugerida nos dois (mescla por nome) e uma conta criada offline nos dois com o mesmo nome.
            a.cadastros.carregarListaSugerida()
            b.cadastros.carregarListaSugerida()
            a.cadastros.salvarConta(Conta(UUID.randomUUID().toString(), "Reserva", TipoConta.POUPANCA, cor = 0, icone = "poupanca"))
            b.cadastros.salvarConta(Conta(UUID.randomUUID().toString(), "RESERVA ", TipoConta.POUPANCA, cor = 0, icone = "poupanca"))
            a.ciclo()
            b.ciclo()
            a.ciclo()

            val sorteio = Random(SEMENTE)
            val excluidos = mutableSetOf<String>()
            val offline = mutableSetOf<Aparelho>()
            repeat(CICLOS) { i ->
                val ap = if (sorteio.nextBoolean()) a else b
                val ativos = ap.ativos().values.toList()
                when (sorteio.nextInt(OPERACOES)) {
                    0, 1 -> ap.novo(UUID.randomUUID().toString(), "Compra $i", sorteio.nextLong(1, 100_000))
                    2 -> ativos.randomOrNull(sorteio)?.let { ap.lancamentos.salvar(it.copy(descricao = "Editado $i")) }
                    3 -> ativos.randomOrNull(sorteio)?.let { ap.lancamentos.excluir(it.id).forEach { e -> excluidos += e.id } }
                    4 -> {
                        // Conflito: os dois editam o mesmo lançamento antes de sincronizar; B edita por último.
                        val comum = a.ativos().keys.intersect(b.ativos().keys).randomOrNull(sorteio)
                        if (comum != null) {
                            a.lancamentos.salvar(a.ativos().getValue(comum).copy(descricao = "A $i"))
                            delay(2)
                            b.lancamentos.salvar(b.ativos().getValue(comum).copy(descricao = "B $i"))
                            a.ciclo()
                            b.ciclo()
                            a.ciclo()
                            assertEquals("B $i", a.ativos()[comum]?.descricao, "a última edição vence (LWW)")
                        }
                    }
                    else -> if (!offline.remove(ap)) offline += ap // entra ou sai do modo offline
                }
                if (ap !in offline) ap.ciclo()
                // Invariante a cada ciclo: o que um aparelho já viu excluído nunca volta a ficar ativo nele.
                listOf(a, b).forEach { d ->
                    val ativosD = d.ativos().keys
                    assertTrue(ativosD.none { it in d.vistosExcluidos }, "exclusão nunca ressuscita")
                    d.vistosExcluidos += excluidos.filter { d.db.lancamentoDao().obter(it)?.deletedAt != null }
                }
            }

            // Reconexão: todos online, ciclos até estabilizar.
            repeat(2) {
                a.ciclo()
                b.ciclo()
            }
            val ativosA = a.ativos()
            val ativosB = b.ativos()
            assertTrue(ativosA.keys.none { it in excluidos } && ativosB.keys.none { it in excluidos }, "nenhum excluído ativo")
            assertEquals(ativosA.keys, ativosB.keys, "mesmos lançamentos ativos")
            ativosA.forEach { (id, l) ->
                val outro = ativosB.getValue(id)
                assertEquals(l.descricao to l.saida, outro.descricao to outro.saida, "mesmo conteúdo em $id")
                assertEquals(l.contaId, outro.contaId)
            }
            assertEquals(a.contas().map { it.id }.toSet(), b.contas().map { it.id }.toSet(), "mesmas contas")
            assertEquals(11, a.contas().size, "lista sugerida + Reserva, sem duplicar")
            assertEquals(0, a.db.syncDao().observarPendentes().first())
            assertEquals(0, b.db.syncDao().observarPendentes().first())

            // SC-006: com os dois online, a alteração de A aparece em B no próximo pull (a cada 30 s em primeiro
            // plano; o envio sai 5 s após a gravação). Aqui o push + pull em si precisa caber folgado em 1 min.
            val inicio = System.currentTimeMillis()
            val idNovo = UUID.randomUUID().toString()
            a.novo(idNovo, "Propagação", 1_00)
            a.ciclo()
            b.sync.sincronizar(apenasPull = true)
            val gasto = System.currentTimeMillis() - inicio
            assertTrue(idNovo in b.ativos().keys)
            assertTrue(
                gasto + (SyncScheduler.ATRASO_GRAVACAO_S * 1_000) + SyncScheduler.INTERVALO_PULL_MS < 60_000,
                "propagação em menos de 1 min (gasto $gasto ms)",
            )
        }

    private companion object {
        const val CICLOS = 100
        const val OPERACOES = 6
        const val SEMENTE = 7
        const val TENTATIVAS_EMAIL = 20
        const val ESPERA_EMAIL_MS = 500L
    }
}
