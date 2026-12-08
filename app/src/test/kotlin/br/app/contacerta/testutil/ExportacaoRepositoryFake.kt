package br.app.contacerta.testutil

import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao

private const val SEPARADOR_LINHAS = "|"

/** Exportação que grava uma linha por lançamento da consulta, para conferir filtro, período e ordenação usados. */
class ExportacaoRepositoryFake(
    private val consulta: ConsultaLancamentosRepository,
) : br.app.contacerta.data.repo.ExportacaoRepository {
    var falhar = false
    val chamadas = mutableListOf<Triple<br.app.contacerta.data.repo.FormatoExportacao, FiltroLancamentos, Periodo>>()

    override suspend fun exportar(
        formato: br.app.contacerta.data.repo.FormatoExportacao,
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
        saida: java.io.OutputStream,
    ): Int {
        if (falhar) throw java.io.IOException("disco cheio")
        chamadas += Triple(formato, filtro, periodo)
        val lista = consulta.listar(filtro, periodo, ordenacao)
        saida.write(lista.joinToString(SEPARADOR_LINHAS) { it.descricao }.toByteArray())
        return lista.size
    }
}
