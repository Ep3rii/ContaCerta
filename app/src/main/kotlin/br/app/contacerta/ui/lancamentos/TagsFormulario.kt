package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.domain.model.FaixaRegra

/** Identificadores estáveis dos campos para testes de UI (independentes do texto exibido). */
object TagsFormulario {
    const val CONTA = "form_conta"
    const val CONTA_DESTINO = "form_conta_destino"
    const val DESCRICAO = "form_descricao"
    const val CATEGORIA = "form_categoria"
    const val SUBCATEGORIA = "form_subcategoria"
    const val VALOR = "form_valor"
    const val SALVAR = "form_salvar"
    const val REPETIR = "form_repetir"
    const val REPETIR_MESES = "form_repetir_meses"

    fun faixa(f: FaixaRegra): String = "form_faixa_${f.name}"

    const val PARCELAS = "form_parcelas"

    fun escopo(e: EscopoParcela): String = "parcela_escopo_${e.name}"
}
