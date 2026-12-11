package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.relatorio.CelulaRelatorio.Data
import br.app.contacerta.domain.relatorio.CelulaRelatorio.Texto
import br.app.contacerta.domain.relatorio.CelulaRelatorio.Valor

/** Transforma o relatório do período em seções de tabela, na ordem da tela (spec 014, US4 e FR-006). */
object MontarDocumento {
    /** Documento com resumo, categorias, contas, formas, regra, maiores gastos, compromissos e lançamentos. */
    fun montar(e: EntradaDocumento): DocumentoRelatorio {
        val r = e.relatorio
        val hora = "%02d:%02d".format(e.geradoEm.hour, e.geradoEm.minute)
        return DocumentoRelatorio(
            titulo = "Relatório ContaCerta: ${e.rotuloPeriodo}",
            subtitulo = "Gerado em ${DataBr.formatar(e.geradoEm.date)} às $hora",
            secoes =
                listOfNotNull(
                    resumo(r),
                    totais("Despesas por categoria", "Categoria", e.despesasPorCategoria),
                    totais("Receitas por categoria", "Categoria", r.receitasPorCategoria),
                    totais("Despesas por conta", "Conta", r.despesasPorConta),
                    SecaoRelatorio(
                        "Despesas por forma",
                        listOf("Forma", "Valor"),
                        e.despesasPorForma.map { (f, v) ->
                            listOf(Texto(f), Valor(v))
                        },
                    ),
                    regra(e),
                    maiores(r),
                    compromissos(r),
                    lancamentos(e),
                ),
        )
    }

    private fun resumo(r: RelatorioDoPeriodo): SecaoRelatorio {
        fun linha(
            nome: String,
            v: Variacao,
        ) = listOf(Texto(nome), Valor(v.atual), v.anterior?.let(::Valor) ?: Texto(""), Texto(v.percentual?.let { "$it%" }.orEmpty()))
        return SecaoRelatorio(
            "Resumo",
            listOf("Item", "No período", "Período anterior", "Variação"),
            listOf(
                linha("Receitas", r.receitas),
                linha("Despesas", r.despesas),
                linha("Saldo", r.saldo),
                listOf(Texto("Gasto médio por dia"), Valor(r.mediaPorDia), Texto(""), Texto("")),
                listOf(Texto("Valor médio de cada gasto"), Valor(r.mediaPorGasto), Texto(""), Texto("")),
            ),
        )
    }

    private fun totais(
        titulo: String,
        coluna: String,
        itens: List<TotalCategoria>,
    ): SecaoRelatorio = SecaoRelatorio(titulo, listOf(coluna, "Valor"), itens.map { listOf(Texto(it.nome), Valor(it.valor)) })

    private fun regra(e: EntradaDocumento): SecaoRelatorio? {
        val regra = e.regra?.takeIf { !it.semReceitas } ?: return null
        return SecaoRelatorio(
            "Regra 50/30/20",
            listOf("Faixa", "Valor", "% da renda", "Meta"),
            regra.faixas.map { f ->
                listOf(
                    Texto(e.nomesFaixas[f.faixa] ?: f.faixa.name),
                    Valor(f.realizado),
                    Texto(PercentualBr.formatar(f.realizado, regra.receitas)),
                    Texto("${f.meta}%"),
                )
            },
        )
    }

    private fun maiores(r: RelatorioDoPeriodo): SecaoRelatorio =
        SecaoRelatorio(
            "Maiores gastos",
            listOf("Data", "Descrição", "Categoria", "Conta", "Valor"),
            r.maioresGastos.map { listOf(Data(it.data), Texto(it.descricao), Texto(it.categoria), Texto(it.conta), Valor(it.valor)) },
        )

    private fun compromissos(r: RelatorioDoPeriodo): SecaoRelatorio =
        SecaoRelatorio(
            "Compromissos dos próximos meses",
            listOf("Mês", "A pagar", "A receber"),
            r.compromissos.map { listOf(Texto(it.mes.rotulo()), Valor(it.aPagar), Valor(it.aReceber)) },
        )

    private fun lancamentos(e: EntradaDocumento): SecaoRelatorio =
        SecaoRelatorio(
            "Lançamentos",
            listOf("Data", "Descrição", "Categoria", "Conta", "Entrada", "Saída"),
            e.lancamentos.sortedBy { it.data }.map { l ->
                listOf(
                    Data(l.data),
                    Texto(l.descricao),
                    Texto(e.nomesCategorias[l.categoriaId].orEmpty()),
                    Texto(e.nomesContas[l.contaId].orEmpty()),
                    Valor(entrada(l)),
                    Valor(saida(l)),
                )
            },
        )

    private fun entrada(l: Lancamento): Money = l.entrada + l.transfEntrada

    private fun saida(l: Lancamento): Money = l.saida + l.transfSaida
}
