package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.DetectorDeCabecalho
import br.app.contacerta.domain.importacao.LeituraPlanilha
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.ParserLinha
import br.app.contacerta.domain.importacao.ResultadoLinha
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Percorre todas as abas do [arquivo] aplicando as regras I1 (abas e colunas) e I2 (linhas); as abas com um ajuste em
 * [mapeamentos] (pelo nome da aba) usam as colunas escolhidas pela pessoa. Chama
 * [aoProgredir] com o total de linhas lidas e respeita o cancelamento da corrotina a cada linha (US4: progresso
 * cancelável). Não grava nada.
 */
suspend fun lerPlanilha(
    arquivo: ArquivoPlanilha,
    mapeamentos: Map<String, MapeamentoManual> = emptyMap(),
    aoProgredir: (linhasLidas: Int) -> Unit = {},
): LeituraPlanilha {
    val leitura = LeituraPlanilha()
    var lidas = 0
    val aoLerLinha: () -> Unit = {
        lidas++
        if (lidas % AVISO_A_CADA == 0) aoProgredir(lidas)
    }
    arquivo.abas.forEach { lerAba(it, leitura, aoLerLinha, mapeamentos[it.nome]) }
    aoProgredir(lidas)
    return leitura
}

private suspend fun lerAba(
    aba: AbaPlanilha,
    leitura: LeituraPlanilha,
    aoLerLinha: () -> Unit,
    manual: MapeamentoManual?,
) {
    val (linhas, parser, primeira) =
        if (manual != null) {
            // Ajuste da pessoa (spec 010): pula até a primeira linha de dados e usa as colunas escolhidas.
            if (!manual.utilizavel) {
                leitura.ignorarAba(aba.nome)
                return
            }
            Triple(
                aba.linhas.drop(manual.primeiraLinhaDeDados).iterator(),
                ParserLinha(manual.mapeamento, manual.conta ?: aba.nome, manual.ordem, manual.positivo),
                manual.primeiraLinhaDeDados,
            )
        } else {
            // O cabeçalho pode estar nas primeiras linhas, em português ou inglês (spec 009).
            val detectado = DetectorDeCabecalho.detectar(aba.linhas.iterator())
            if (detectado == null) {
                leitura.ignorarAba(aba.nome)
                return
            }
            Triple(detectado.linhas, ParserLinha(detectado.mapeamento, aba.nome, detectado.ordem), detectado.linhaCabecalho + 1)
        }
    leitura.lerAba(aba.nome)
    // Número da linha como a pessoa vê na planilha (a primeira é 1), para a revisão (spec 011).
    var numero = primeira
    while (linhas.hasNext()) {
        currentCoroutineContext().ensureActive()
        val celulas = linhas.next()
        numero++
        val resultado = parser.interpretar(celulas)
        val problema =
            if (resultado == ResultadoLinha.SemData ||
                resultado == ResultadoLinha.Invalida
            ) {
                parser.problema(celulas, aba.nome, numero)
            } else {
                null
            }
        leitura.registrar(resultado, problema)
        aoLerLinha()
    }
}

private const val AVISO_A_CADA = 200
