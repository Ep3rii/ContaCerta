package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Id

/** Identificadores da tela de categorias para testes de UI. */
object TagsCadastros {
    const val NOVA_CATEGORIA = "categorias_nova"
    const val NOME = "cadastro_nome"
    const val TIPO = "cadastro_tipo"
    const val REGRA = "cadastro_regra"
    const val ARQUIVADO = "cadastro_arquivado"
    const val SALVAR = "cadastro_salvar"
    const val EXCLUIR = "cadastro_excluir"

    fun aba(a: AbaCategorias): String = "categorias_aba_${a.name}"

    fun categoria(id: Id): String = "categoria_$id"

    const val NOVA_SUBCATEGORIA = "subcategoria_nova"

    fun subcategoria(id: Id): String = "subcategoria_$id"
}
