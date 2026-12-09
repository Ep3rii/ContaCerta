package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity

/** Leituras e marcações por tabela usadas pelo motor de sincronização (contracts/sync-protocol.md). */
@Suppress("TooManyFunctions")
@Dao
interface SyncLocalDao {
    /** Registros marcados para envio (`dirty`). */
    @Query("SELECT * FROM grupos WHERE dirty = 1 LIMIT :limite")
    suspend fun gruposPendentes(limite: Int): List<GrupoEntity>

    /** Registros marcados para envio (`dirty`). */
    @Query("SELECT * FROM contas WHERE dirty = 1 LIMIT :limite")
    suspend fun contasPendentes(limite: Int): List<ContaEntity>

    /** Registros marcados para envio (`dirty`). */
    @Query("SELECT * FROM categorias WHERE dirty = 1 LIMIT :limite")
    suspend fun categoriasPendentes(limite: Int): List<CategoriaEntity>

    /** Registros marcados para envio (`dirty`). */
    @Query("SELECT * FROM subcategorias WHERE dirty = 1 LIMIT :limite")
    suspend fun subcategoriasPendentes(limite: Int): List<SubcategoriaEntity>

    /** Pendentes em ordem de `transferencia_id`, para os dois lados de um par caírem no mesmo lote. */
    @Query("SELECT * FROM lancamentos WHERE dirty = 1 ORDER BY transferencia_id, id LIMIT :limite")
    suspend fun lancamentosPendentes(limite: Int): List<LancamentoEntity>

    /** Os dois lados de uma transferência, pendentes ou não. */
    @Query("SELECT * FROM lancamentos WHERE transferencia_id = :transferenciaId")
    suspend fun ladosDoPar(transferenciaId: String): List<LancamentoEntity>

    /** Registros marcados para envio (`dirty`). */
    @Query("SELECT * FROM config_usuario WHERE dirty = 1")
    suspend fun configPendente(): List<ConfigUsuarioEntity>

    // "Enviado" só se o registro não mudou durante o envio (updated_at igual ao enviado).

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE grupos SET dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun grupoEnviado(
        id: String,
        updatedAt: Long,
    )

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE contas SET dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun contaEnviada(
        id: String,
        updatedAt: Long,
    )

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE categorias SET dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun categoriaEnviada(
        id: String,
        updatedAt: Long,
    )

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE subcategorias SET dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun subcategoriaEnviada(
        id: String,
        updatedAt: Long,
    )

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE lancamentos SET dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun lancamentoEnviado(
        id: String,
        updatedAt: Long,
    )

    /** Marca como enviado, se o `updated_at` não mudou durante o envio. */
    @Query("UPDATE config_usuario SET dirty = 0 WHERE updated_at = :updatedAt")
    suspend fun configEnviada(updatedAt: Long)

    // Mescla por nome: o cadastro que o outro lado nunca conheceu é apagado fisicamente.

    /** Apaga fisicamente o cadastro local substituído pelo da nuvem na mescla por nome. */
    @Query("DELETE FROM grupos WHERE id = :id")
    suspend fun apagarGrupo(id: String)

    /** Apaga fisicamente o cadastro local substituído pelo da nuvem na mescla por nome. */
    @Query("DELETE FROM contas WHERE id = :id")
    suspend fun apagarConta(id: String)

    /** Apaga fisicamente o cadastro local substituído pelo da nuvem na mescla por nome. */
    @Query("DELETE FROM categorias WHERE id = :id")
    suspend fun apagarCategoria(id: String)

    /** Apaga fisicamente o cadastro local substituído pelo da nuvem na mescla por nome. */
    @Query("DELETE FROM subcategorias WHERE id = :id")
    suspend fun apagarSubcategoria(id: String)

    /** Marca como excluído o cadastro unido a outro de mesmo nome, quando os outros aparelhos já o conhecem. */
    @Query("UPDATE grupos SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE id = :id")
    suspend fun excluirGrupo(
        id: String,
        agora: Long,
        aparelho: String,
    )

    /** Marca como excluído o cadastro unido a outro de mesmo nome, quando os outros aparelhos já o conhecem. */
    @Query("UPDATE contas SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE id = :id")
    suspend fun excluirConta(
        id: String,
        agora: Long,
        aparelho: String,
    )

    /** Marca como excluído o cadastro unido a outro de mesmo nome, quando os outros aparelhos já o conhecem. */
    @Query("UPDATE categorias SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE id = :id")
    suspend fun excluirCategoria(
        id: String,
        agora: Long,
        aparelho: String,
    )

    /** Marca como excluído o cadastro unido a outro de mesmo nome, quando os outros aparelhos já o conhecem. */
    @Query("UPDATE subcategorias SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE id = :id")
    suspend fun excluirSubcategoria(
        id: String,
        agora: Long,
        aparelho: String,
    )

    // Reapontamento das referências de um cadastro mesclado (marcadas para reenvio com novo updated_at).

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query(
        "UPDATE lancamentos SET conta_id = CASE WHEN conta_id = :de THEN :para ELSE conta_id END, " +
            "conta_vinculada_id = CASE WHEN conta_vinculada_id = :de THEN :para ELSE conta_vinculada_id END, " +
            "dirty = 1, updated_at = :agora, device_id = :aparelho WHERE conta_id = :de OR conta_vinculada_id = :de",
    )
    suspend fun reapontarConta(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query("UPDATE lancamentos SET categoria_id = :para, dirty = 1, updated_at = :agora, device_id = :aparelho WHERE categoria_id = :de")
    suspend fun reapontarCategoriaEmLancamentos(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query("UPDATE subcategorias SET categoria_id = :para, dirty = 1, updated_at = :agora, device_id = :aparelho WHERE categoria_id = :de")
    suspend fun reapontarCategoriaEmSubcategorias(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query(
        "UPDATE lancamentos SET subcategoria_id = :para, dirty = 1, updated_at = :agora, device_id = :aparelho WHERE subcategoria_id = :de",
    )
    suspend fun reapontarSubcategoria(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query("UPDATE lancamentos SET grupo_id = :para, dirty = 1, updated_at = :agora, device_id = :aparelho WHERE grupo_id = :de")
    suspend fun reapontarGrupoEmLancamentos(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )

    /** Troca as referências de `de` por `para` e marca os registros alterados para reenvio. */
    @Query(
        "UPDATE categorias SET grupo_padrao_id = :para, dirty = 1, updated_at = :agora, device_id = :aparelho WHERE grupo_padrao_id = :de",
    )
    suspend fun reapontarGrupoEmCategorias(
        de: String,
        para: String,
        agora: Long,
        aparelho: String,
    )
}
