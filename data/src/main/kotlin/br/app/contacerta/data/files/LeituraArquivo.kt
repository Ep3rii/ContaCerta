package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.DetectorDeCabecalho
import br.app.contacerta.domain.importacao.LeituraPlanilha
import br.app.contacerta.domain.importacao.ParserLinha
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Percorre todas as abas do [arquivo] aplicando as regras I1 (abas e colunas) e I2 (linhas). Chama
 * [aoProgredir] com o total de linhas lidas e respeita o cancelamento da corrotina a cada linha (US4: progresso
 * cancelável). Não grava nada.
 */
suspend fun lerPlanilha(
    arquivo: ArquivoPlanilha,
    aoProgredir: (linhasLidas: Int) -> Unit = {},
): LeituraPlanilha {
    val leitura = LeituraPlanilha()
    var lidas = 0
    val aoLerLinha: () -> Unit = {
        lidas++
        if (lidas % AVISO_A_CADA == 0) aoProgredir(lidas)
    }
    arquivo.abas.forEach { lerAba(it, leitura, aoLerLinha) }
    aoProgredir(lidas)
    return leitura
}

private suspend fun lerAba(
    aba: AbaPlanilha,
    leitura: LeituraPlanilha,
    aoLerLinha: () -> Unit,
) {
    // O cabeçalho pode estar nas primeiras linhas, em português ou inglês (spec 009).
    val detectado = DetectorDeCabecalho.detectar(aba.linhas.iterator())
    if (detectado == null) {
        leitura.ignorarAba(aba.nome)
        return
    }
    leitura.lerAba(aba.nome)
    val linhas = detectado.linhas
    val parser = ParserLinha(detectado.mapeamento, aba.nome, detectado.ordem)
    while (linhas.hasNext()) {
        currentCoroutineContext().ensureActive()
        leitura.registrar(parser.interpretar(linhas.next()))
        aoLerLinha()
    }
}

private const val AVISO_A_CADA = 200
