package br.app.contacerta.benchmark

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Infraestrutura do Macrobenchmark (T165), presente só no build `benchmarkRelease`: grava `quantidade`
 * lançamentos de saída numa transação para medir lista e filtro com volume (SC-005). Protegido pela
 * permissão `DUMP` (só o shell do adb consegue chamar). Não é dado de exemplo do app: nunca é publicado.
 */
@AndroidEntryPoint
class SemeadorBenchmark : BroadcastReceiver() {
    @Inject lateinit var cadastros: CadastroRepository

    @Inject lateinit var lancamentos: LancamentoRepository

    @Inject lateinit var preferencias: PreferenciasRepository

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val quantidade = intent.getIntExtra("quantidade", PADRAO)
        val pendente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                semear(quantidade)
            } finally {
                pendente.finish()
            }
        }
    }

    private suspend fun semear(quantidade: Int) {
        if (lancamentos.observarTodos().first().size >= quantidade) return
        if (cadastros.observarContas().first().isEmpty()) cadastros.carregarListaSugerida()
        preferencias.atualizar { it.copy(primeiraAberturaConcluida = true) }
        val contas = cadastros.observarContas().first()
        val categoria = cadastros.observarCategorias().first().first { it.nome == "Alimentação" }
        val grupo = cadastros.observarGrupos().first().first { it.nome == "Necessidades" }
        val novos =
            (0 until quantidade).map { i ->
                Lancamento(
                    UUID.randomUUID().toString(),
                    LocalDate.fromEpochDays(INICIO + i % DIAS),
                    TipoLancamento.SAIDA,
                    contas[i % contas.size].id,
                    null,
                    "${DESCRICOES[i % DESCRICOES.size]} $i",
                    categoria.id,
                    null,
                    grupo.id,
                    saida = Money(VALOR_BASE + i % VALOR_BASE),
                )
            }
        lancamentos.substituir(emptyList(), novos)
    }

    private companion object {
        const val PADRAO = 10_000
        const val INICIO = 20_089 // 2025-01-01
        const val DIAS = 730
        const val VALOR_BASE = 1_000L
        val DESCRICOES = listOf("Mercado", "Padaria", "Farmácia", "Combustível", "Restaurante", "Feira")
    }
}
