package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.LeituraPlanilha
import br.app.contacerta.domain.importacao.MapeamentoColunas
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
    for (aba in arquivo.abas) {
        val linhas = aba.linhas.iterator()
        val mapeamento = if (linhas.hasNext()) MapeamentoColunas.deCabecalho(linhas.next()) else null
        if (mapeamento == null) {
            leitura.ignorarAba(aba.nome)
            continue
        }
        leitura.lerAba(aba.nome)
        val parser = ParserLinha(mapeamento, aba.nome)
        while (linhas.hasNext()) {
            currentCoroutineContext().ensureActive()
            leitura.registrar(parser.interpretar(linhas.next()))
            lidas++
            if (lidas % AVISO_A_CADA == 0) aoProgredir(lidas)
        }
    }
    aoProgredir(lidas)
    return leitura
}

private const val AVISO_A_CADA = 200
