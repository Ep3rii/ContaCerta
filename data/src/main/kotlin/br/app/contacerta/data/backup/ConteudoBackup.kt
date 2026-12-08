package br.app.contacerta.data.backup

import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity

/** Todas as tabelas sincronizáveis, com tombstones. */
data class ConteudoBackup(
    val grupos: List<GrupoEntity>,
    val contas: List<ContaEntity>,
    val categorias: List<CategoriaEntity>,
    val subcategorias: List<SubcategoriaEntity>,
    val lancamentos: List<LancamentoEntity>,
    val config: ConfigUsuarioEntity?,
) {
    /** Quantidade de registros ativos por tabela (vai para o manifesto). */
    fun contagens(): Map<String, Int> =
        mapOf(
            "contas" to contas.count { it.deletedAt == null },
            "grupos" to grupos.count { it.deletedAt == null },
            "categorias" to categorias.count { it.deletedAt == null },
            "subcategorias" to subcategorias.count { it.deletedAt == null },
            "lancamentos" to lancamentos.count { it.deletedAt == null },
        )
}
