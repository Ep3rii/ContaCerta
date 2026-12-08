package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Uma linha da planilha já interpretada, ainda com nomes de cadastros (os ids são resolvidos no plano). */
data class LinhaImportada(
    val data: LocalDate,
    val conta: String,
    val descricao: String,
    val categoria: String,
    val subcategoria: String,
    val entrada: Money,
    val saida: Money,
    val transfEntrada: Money,
    val transfSaida: Money,
    val contaVinculada: String,
    val grupo: String,
)
