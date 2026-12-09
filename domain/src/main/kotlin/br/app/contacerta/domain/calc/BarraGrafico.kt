package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Uma barra do gráfico: as datas que ela cobre, os totais e os textos de baixo e do leitor de tela. */
data class BarraGrafico(
    val inicio: LocalDate,
    val fim: LocalDate,
    val receitas: Money,
    val despesas: Money,
    val rotulo: String,
    val descricao: String,
)
