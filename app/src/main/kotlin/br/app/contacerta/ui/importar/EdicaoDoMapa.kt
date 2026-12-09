package br.app.contacerta.ui.importar

import br.app.contacerta.domain.importacao.AbaInspecionada
import br.app.contacerta.domain.importacao.CampoPlanilha
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.OrdemData
import br.app.contacerta.domain.importacao.SentidoDoValor

/**
 * Estado da tela "Ajuste as colunas" (spec 010): as abas inspecionadas, a aba à vista e o ajuste de cada uma. Cada
 * mudança devolve uma cópia, para a tela e os testes não dependerem do ViewModel.
 */
data class EdicaoDoMapa(
    val abas: List<AbaInspecionada>,
    val atual: Int,
    val escolhas: Map<String, MapeamentoManual>,
) {
    /** Aba à vista. */
    val aba: AbaInspecionada get() = abas[atual]

    /** Ajuste da aba à vista. */
    val mapa: MapeamentoManual get() = escolhas[aba.nome] ?: aba.sugerido

    /** "Continuar" só com uma data e uma descrição ou um valor na aba à vista. */
    val podeContinuar: Boolean get() = mapa.utilizavel

    /** Mostra outra aba. */
    fun comAba(nome: String): EdicaoDoMapa = copy(atual = abas.indexOfFirst { it.nome == nome }.coerceAtLeast(0))

    /** Diz o que é a [coluna]; `null` ignora a coluna. Um campo só pode estar numa coluna: sai da anterior. */
    fun comCampo(
        coluna: Int,
        campo: CampoPlanilha?,
    ): EdicaoDoMapa {
        val outras = mapa.colunas.filter { (i, c) -> i != coluna && c != campo }
        return mudar(mapa.copy(colunas = if (campo == null) outras else outras + (coluna to campo)))
    }

    /** Linha do cabeçalho; `null` = a aba não tem cabeçalho. */
    fun comCabecalho(linha: Int?): EdicaoDoMapa = mudar(mapa.copy(linhaCabecalho = linha))

    fun comOrdem(ordem: OrdemData): EdicaoDoMapa = mudar(mapa.copy(ordem = ordem))

    fun comPositivo(sentido: SentidoDoValor): EdicaoDoMapa = mudar(mapa.copy(positivo = sentido))

    /** Conta dos lançamentos sem coluna de conta; `null` = o nome da aba. */
    fun comConta(conta: String?): EdicaoDoMapa = mudar(mapa.copy(conta = conta))

    private fun mudar(novo: MapeamentoManual): EdicaoDoMapa = copy(escolhas = escolhas + (aba.nome to novo))

    companion object {
        /** Começa pela primeira aba [pendentes] (ou pela primeira), com os ajustes que já existem. */
        fun de(
            abas: List<AbaInspecionada>,
            existentes: Map<String, MapeamentoManual>,
            pendentes: List<String> = emptyList(),
        ): EdicaoDoMapa {
            val inicio = abas.indexOfFirst { it.nome in pendentes }.coerceAtLeast(0)
            return EdicaoDoMapa(abas, inicio, existentes.filterKeys { nome -> abas.any { it.nome == nome } })
        }
    }
}
