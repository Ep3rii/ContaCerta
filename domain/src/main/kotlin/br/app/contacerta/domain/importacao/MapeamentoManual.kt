package br.app.contacerta.domain.importacao

/**
 * O que cada coluna de uma aba significa, escolhido ou confirmado pela pessoa na tela "Ajuste as colunas" (spec 010).
 * [linhaCabecalho] é o índice da linha de títulos (`null`: a aba não tem cabeçalho); [positivo] diz o que é um valor
 * positivo numa coluna de valor única; [conta] substitui o nome da aba como conta padrão.
 */
data class MapeamentoManual(
    val linhaCabecalho: Int?,
    val colunas: Map<Int, CampoPlanilha>,
    val ordem: OrdemData = OrdemData.DIA_MES,
    val positivo: SentidoDoValor = SentidoDoValor.ENTRADA,
    val ingles: Boolean = false,
    val conta: String? = null,
) {
    /** Mapeamento usado na leitura das linhas. */
    val mapeamento: MapeamentoColunas get() = MapeamentoColunas.manual(colunas, ingles)

    /** `true` com uma data e uma descrição ou um valor. */
    val utilizavel: Boolean get() = mapeamento.utilizavel

    /** Índice da primeira linha de dados. */
    val primeiraLinhaDeDados: Int get() = (linhaCabecalho ?: -1) + 1

    /** `true` se há uma coluna de valor única, sem entrada e saída separadas. */
    val temValorUnico: Boolean
        get() = CampoPlanilha.VALOR in colunas.values && CampoPlanilha.ENTRADA !in colunas.values && CampoPlanilha.SAIDA !in colunas.values
}
