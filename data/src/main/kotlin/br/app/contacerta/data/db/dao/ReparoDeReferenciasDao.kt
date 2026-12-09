package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Um aparelho sem rede pode continuar usando um cadastro que outro aparelho já uniu a um de mesmo nome. Depois de receber
 * os dados, quem aponta para o excluído passa a apontar para o ativo com o mesmo nome.
 */
@Suppress("TooManyFunctions") // Uma consulta por referência.
@Dao
interface ReparoDeReferenciasDao {
    /** Corrige todas as referências e traz de volta os cadastros em uso; sem nada a corrigir, nenhum registro muda. */
    @Transaction
    suspend fun reparar(
        agora: Long,
        aparelho: String,
    ) {
        apontar(agora, aparelho)
        reviverContas(agora, aparelho)
        reviverCategorias(agora, aparelho)
        reviverSubcategorias(agora, aparelho)
        reviverGrupos(agora, aparelho)
        // Um excluído de mesmo nome que o revivido também passa a apontar para ele.
        apontar(agora, aparelho)
    }

    /** Passa quem usa um cadastro excluído para o ativo de mesmo nome. */
    @Transaction
    suspend fun apontar(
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

    /** Traz de volta o cadastro excluído que um lançamento ativo ainda usa: nenhum lançamento fica sem dono. */
    @Query(
        "UPDATE contas SET deleted_at = NULL, dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE id IN (SELECT MIN(id) FROM contas WHERE deleted_at IS NOT NULL " +
            "AND id IN (SELECT conta_id FROM lancamentos WHERE deleted_at IS NULL " +
            "UNION SELECT conta_vinculada_id FROM lancamentos WHERE deleted_at IS NULL) " +
            "GROUP BY nome_norm)",
    )
    suspend fun reviverContas(
        agora: Long,
        aparelho: String,
    )

    /** Traz de volta o cadastro excluído que um lançamento ativo ainda usa: nenhum lançamento fica sem dono. */
    @Query(
        "UPDATE categorias SET deleted_at = NULL, dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE id IN (SELECT MIN(id) FROM categorias WHERE deleted_at IS NOT NULL " +
            "AND id IN (SELECT categoria_id FROM lancamentos WHERE deleted_at IS NULL) " +
            "GROUP BY nome_norm)",
    )
    suspend fun reviverCategorias(
        agora: Long,
        aparelho: String,
    )

    /** Traz de volta o cadastro excluído que um lançamento ativo ainda usa: nenhum lançamento fica sem dono. */
    @Query(
        "UPDATE subcategorias SET deleted_at = NULL, dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE id IN (SELECT MIN(id) FROM subcategorias WHERE deleted_at IS NOT NULL " +
            "AND id IN (SELECT subcategoria_id FROM lancamentos WHERE deleted_at IS NULL) " +
            "GROUP BY categoria_id, nome_norm)",
    )
    suspend fun reviverSubcategorias(
        agora: Long,
        aparelho: String,
    )

    /** Traz de volta o cadastro excluído que um lançamento ativo ainda usa: nenhum lançamento fica sem dono. */
    @Query(
        "UPDATE grupos SET deleted_at = NULL, dirty = 1, updated_at = MAX(updated_at + 1, :agora), device_id = :aparelho " +
            "WHERE id IN (SELECT MIN(id) FROM grupos WHERE deleted_at IS NOT NULL " +
            "AND id IN (SELECT grupo_id FROM lancamentos WHERE deleted_at IS NULL) " +
            "GROUP BY nome_norm)",
    )
    suspend fun reviverGrupos(
        agora: Long,
        aparelho: String,
    )
}
