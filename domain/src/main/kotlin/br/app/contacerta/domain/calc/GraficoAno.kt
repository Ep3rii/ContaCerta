package br.app.contacerta.domain.calc

/** Os 12 meses de um ano para o gráfico de barras. */
data class GraficoAno(
    val ano: Int,
    val meses: List<TotalMes>,
)
