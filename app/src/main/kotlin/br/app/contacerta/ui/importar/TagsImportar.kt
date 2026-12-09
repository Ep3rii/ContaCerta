package br.app.contacerta.ui.importar

/** Identificadores da tela de importação para testes de UI. */
object TagsImportar {
    const val ESCOLHER = "importar_escolher"
    const val ACRESCENTAR = "importar_modo_acrescentar"
    const val SUBSTITUIR = "importar_modo_substituir"
    const val CONFIRMAR = "importar_confirmar"
    const val CANCELAR = "importar_cancelar"
    const val DESFAZER = "importar_desfazer"
    const val RESUMO = "importar_resumo"
    const val CONCLUIDA = "importar_concluida"
    const val AJUSTAR = "importar_ajustar_colunas"
    const val MAPA_ABA = "mapa_aba"
    const val MAPA_CABECALHO = "mapa_cabecalho"
    const val MAPA_CONTA = "mapa_conta"
    const val MAPA_CONTINUAR = "mapa_continuar"

    const val REVISAO_USAR = "revisao_usar"
    const val REVISAO_TODAS = "revisao_para_todas"

    fun coluna(i: Int): String = "mapa_coluna_$i"

    fun problema(i: Int): String = "revisao_linha_$i"
}
