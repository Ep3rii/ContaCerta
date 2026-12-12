package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.LancamentoRepository

/**
 * Edição de um mês de uma série de repetição (spec 021, R4). Cada mês guarda a própria data e a própria marca de
 * repetição: só o mais recente da série tem a marca, e é a partir dele que a série anda.
 */
internal class EdicaoDeSerie(
    private val repo: LancamentoRepository,
) {
    /**
     * Grava [editado] (o mês [original] com os dados do formulário) com o [escopo] escolhido: só ele, ou ele e os
     * seguintes. Com [repetir] desligado e os seguintes, a série acaba no mês editado e os seguintes são excluídos.
     */
    suspend fun salvar(
        editado: Lancamento,
        original: Lancamento,
        repetir: Boolean,
        escopo: EscopoParcela,
    ) {
        val serie = requireNotNull(original.serieId) { "Lançamento ${original.id} sem série: esperado um mês de uma repetição" }
        val doMes = editado.copy(repetirDia = original.repetirDia, repetirAte = original.repetirAte, serieId = serie)
        if (escopo == EscopoParcela.SO_ESTA) {
            repo.salvar(doMes)
            return
        }
        val membros = repo.obterSerie(serie)
        val seguintes = membros.filter { it.id != original.id && (escopo == EscopoParcela.TODAS || it.data > original.data) }
        if (!repetir) {
            // Encerrar: o mês editado fica sem marca e os seguintes saem.
            repo.salvar(doMes.copy(repetirDia = null, repetirAte = null))
            seguintes.filter { it.data > original.data }.forEach { repo.excluir(it.id) }
            return
        }
        val outros =
            seguintes.map {
                doMes.copy(id = it.id, data = it.data, repetirDia = it.repetirDia, repetirAte = it.repetirAte, origem = it.origem)
            }
        repo.substituir(emptyList(), listOf(doMes) + outros)
    }
}
