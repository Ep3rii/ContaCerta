package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `contas`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface ContaDao {
    /** Observa as contas não excluídas, ordenadas por `ordem` e depois por nome. */
    @Query("SELECT * FROM contas WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivas(): Flow<List<ContaEntity>>

    /** Busca a conta pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM contas WHERE id = :id")
    suspend fun obter(id: String): ContaEntity?

    /** Busca a conta ativa cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM contas WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): ContaEntity?

    /** Insere a [conta] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(conta: ContaEntity)
}

/** Acesso à tabela `grupos`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface GrupoDao {
    /** Observa os grupos não excluídos, ordenados por `ordem` e depois por nome. */
    @Query("SELECT * FROM grupos WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivos(): Flow<List<GrupoEntity>>

    /** Busca o grupo pelo [id], inclusive se estiver excluído; `null` se não existir. */
    @Query("SELECT * FROM grupos WHERE id = :id")
    suspend fun obter(id: String): GrupoEntity?

    /** Busca o grupo ativo cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM grupos WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): GrupoEntity?

    /** Insere o [grupo] ou substitui o existente com o mesmo id. */
    @Upsert
    suspend fun upsert(grupo: GrupoEntity)
}

/** Acesso à tabela `categorias`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface CategoriaDao {
    /** Observa as categorias não excluídas, ordenadas por `ordem` e depois por nome. */
    @Query("SELECT * FROM categorias WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivas(): Flow<List<CategoriaEntity>>

    /** Inclui arquivadas e excluídas, para exibir nomes em históricos. */
    @Query("SELECT * FROM categorias")
    fun observarTodas(): Flow<List<CategoriaEntity>>

    /** Busca a categoria pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM categorias WHERE id = :id")
    suspend fun obter(id: String): CategoriaEntity?

    /** Busca a categoria ativa cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM categorias WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): CategoriaEntity?

    /** Insere a [categoria] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(categoria: CategoriaEntity)
}

/** Acesso à tabela `subcategorias`. O nome é único dentro da categoria-mãe, comparado pela forma normalizada (`nome_norm`). */
@Dao
interface SubcategoriaDao {
    /** Observa as subcategorias não excluídas, ordenadas por nome. */
    @Query("SELECT * FROM subcategorias WHERE deleted_at IS NULL ORDER BY nome")
    fun observarAtivas(): Flow<List<SubcategoriaEntity>>

    /** Busca a subcategoria pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM subcategorias WHERE id = :id")
    suspend fun obter(id: String): SubcategoriaEntity?

    /** Busca a subcategoria ativa da categoria [categoriaId] cujo nome normalizado é [nomeNorm]; `null` se não houver. */
    @Query(
        "SELECT * FROM subcategorias WHERE categoria_id = :categoriaId AND nome_norm = :nomeNorm " +
            "AND deleted_at IS NULL LIMIT 1",
    )
    suspend fun obterPorNome(
        categoriaId: String,
        nomeNorm: String,
    ): SubcategoriaEntity?

    /** Insere a [subcategoria] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(subcategoria: SubcategoriaEntity)
}

/** Acesso à tabela `lancamentos`. Valores em centavos, `data` em epochDay; exclusão é lógica (`deleted_at`). */
@Dao
interface LancamentoDao {
    /** Observa os lançamentos não excluídos, do mais recente para o mais antigo (por `data` e depois `created_at`). */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL ORDER BY data DESC, created_at DESC")
    fun observarAtivos(): Flow<List<LancamentoEntity>>

    /** Busca o lançamento pelo [id], inclusive se estiver excluído; `null` se não existir. */
    @Query("SELECT * FROM lancamentos WHERE id = :id")
    suspend fun obter(id: String): LancamentoEntity?

    /** Lista os lançamentos não excluídos que repetem todo mês. */
    @Query("SELECT * FROM lancamentos WHERE repetir_dia IS NOT NULL AND deleted_at IS NULL")
    suspend fun obterRepetindo(): List<LancamentoEntity>

    /** Lista as pernas (saída e entrada) da transferência [transferenciaId], inclusive as excluídas. */
    @Query("SELECT * FROM lancamentos WHERE transferencia_id = :transferenciaId")
    suspend fun obterPorTransferencia(transferenciaId: String): List<LancamentoEntity>

    /** Insere o [lancamento] ou substitui o existente com o mesmo id. */
    @Upsert
    suspend fun upsert(lancamento: LancamentoEntity)

    /** Insere ou substitui todos os [lancamentos] numa única operação (ex.: as duas pernas de uma transferência). */
    @Upsert
    suspend fun upsertTodos(lancamentos: List<LancamentoEntity>)
}

/** Acesso à tabela `config_usuario`, que tem uma única linha (`id = 1`). */
@Dao
interface ConfigUsuarioDao {
    /** Observa a configuração do usuário; emite `null` enquanto ela ainda não foi gravada. */
    @Query("SELECT * FROM config_usuario WHERE id = 1")
    fun observar(): Flow<ConfigUsuarioEntity?>

    /** Lê a configuração do usuário uma vez; `null` se ainda não foi gravada. */
    @Query("SELECT * FROM config_usuario WHERE id = 1")
    suspend fun obter(): ConfigUsuarioEntity?

    /** Grava a configuração do usuário, criando ou substituindo a linha única. */
    @Upsert
    suspend fun upsert(config: ConfigUsuarioEntity)
}
