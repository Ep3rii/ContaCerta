package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Um aparelho sem rede pode continuar usando um cadastro que outro aparelho já uniu a um de mesmo nome. Depois de receber
 * os dados, quem aponta para o excluído passa a apontar para o ativo com o mesmo nome.
 */
@Dao
interface ReparoDeReferenciasDao {
    /** Corrige todas as referências; sem nada a corrigir, nenhum registro muda. */
    @Transaction
    suspend fun reparar(
        agora: Long,
        aparelho: String,
    ) {
        contas(agora, aparelho)
        contasVinculadas(agora, aparelho)
        categorias(agora, aparelho)
        categoriasDasSubcategorias(agora, aparelho)
        subcategorias(agora, aparelho)
        grupos(agora, aparelho)
        gruposDasCategorias(agora, aparelho)
    }

    /** Corrige `lancamentos.conta_id`. */
    @Query(
        "UPDATE lancamentos SET conta_id = (SELECT a.id FROM contas a JOIN contas x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = lancamentos.conta_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM contas x JOIN contas a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = lancamentos.conta_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun contas(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `lancamentos.conta_vinculada_id`. */
    @Query(
        "UPDATE lancamentos SET conta_vinculada_id = (SELECT a.id FROM contas a JOIN contas x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = lancamentos.conta_vinculada_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM contas x JOIN contas a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = lancamentos.conta_vinculada_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun contasVinculadas(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `lancamentos.categoria_id`. */
    @Query(
        "UPDATE lancamentos SET categoria_id = (SELECT a.id FROM categorias a JOIN categorias x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = lancamentos.categoria_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM categorias x JOIN categorias a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = lancamentos.categoria_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun categorias(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `subcategorias.categoria_id`. */
    @Query(
        "UPDATE subcategorias SET categoria_id = (SELECT a.id FROM categorias a JOIN categorias x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = subcategorias.categoria_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM categorias x JOIN categorias a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = subcategorias.categoria_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun categoriasDasSubcategorias(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `lancamentos.subcategoria_id`. */
    @Query(
        "UPDATE lancamentos SET subcategoria_id = (SELECT a.id FROM subcategorias a JOIN subcategorias x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = lancamentos.subcategoria_id AND a.deleted_at IS NULL AND a.categoria_id = lancamentos.categoria_id LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM subcategorias x JOIN subcategorias a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = lancamentos.subcategoria_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL " +
            "AND a.categoria_id = lancamentos.categoria_id)",
    )
    suspend fun subcategorias(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `lancamentos.grupo_id`. */
    @Query(
        "UPDATE lancamentos SET grupo_id = (SELECT a.id FROM grupos a JOIN grupos x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = lancamentos.grupo_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM grupos x JOIN grupos a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = lancamentos.grupo_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun grupos(
        agora: Long,
        aparelho: String,
    )

    /** Corrige `categorias.grupo_padrao_id`. */
    @Query(
        "UPDATE categorias SET grupo_padrao_id = (SELECT a.id FROM grupos a JOIN grupos x ON x.nome_norm = a.nome_norm " +
            "WHERE x.id = categorias.grupo_padrao_id AND a.deleted_at IS NULL LIMIT 1), " +
            "dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE deleted_at IS NULL AND EXISTS (SELECT 1 FROM grupos x JOIN grupos a ON a.nome_norm = x.nome_norm " +
            "WHERE x.id = categorias.grupo_padrao_id AND x.deleted_at IS NOT NULL AND a.deleted_at IS NULL)",
    )
    suspend fun gruposDasCategorias(
        agora: Long,
        aparelho: String,
    )
}
