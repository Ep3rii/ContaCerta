package br.app.contacerta.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import br.app.contacerta.data.db.dao.BackupDao
import br.app.contacerta.data.db.dao.CategoriaDao
import br.app.contacerta.data.db.dao.ConfigUsuarioDao
import br.app.contacerta.data.db.dao.ContaDao
import br.app.contacerta.data.db.dao.ContaResumoDao
import br.app.contacerta.data.db.dao.ExportacaoDao
import br.app.contacerta.data.db.dao.GravacaoImportacaoDao
import br.app.contacerta.data.db.dao.GrupoDao
import br.app.contacerta.data.db.dao.ImportacaoDao
import br.app.contacerta.data.db.dao.LancamentoDao
import br.app.contacerta.data.db.dao.LancamentoFiltroDao
import br.app.contacerta.data.db.dao.ManutencaoCadastrosDao
import br.app.contacerta.data.db.dao.ResumoDao
import br.app.contacerta.data.db.dao.SubcategoriaDao
import br.app.contacerta.data.db.dao.SyncDao
import br.app.contacerta.data.db.dao.SyncLocalDao
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.ConversoresListas
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.ImportacaoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.db.entity.SyncLogEntity
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Banco local, fonte de verdade do aparelho (Princípio I).
 * Versões: 1 = fundação; 2 = tabela `importacoes` (US4); 3 = `sync_cursor` e `sync_log` (US7);
 * 4 = `lancamentos.repetir_dia` (spec 003). Migrações automáticas.
 */
@Database(
    entities = [
        ContaEntity::class,
        GrupoEntity::class,
        CategoriaEntity::class,
        SubcategoriaEntity::class,
        LancamentoEntity::class,
        ConfigUsuarioEntity::class,
        ImportacaoEntity::class,
        SyncCursorEntity::class,
        SyncLogEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
@TypeConverters(ConversoresListas::class)
abstract class ContaCertaDatabase : RoomDatabase() {
    /** Acesso às contas. */
    abstract fun contaDao(): ContaDao

    /** Acesso aos grupos. */
    abstract fun grupoDao(): GrupoDao

    /** Acesso às categorias. */
    abstract fun categoriaDao(): CategoriaDao

    /** Acesso às subcategorias. */
    abstract fun subcategoriaDao(): SubcategoriaDao

    /** Acesso aos lançamentos. */
    abstract fun lancamentoDao(): LancamentoDao

    /** Acesso à linha única de metas 50/30/20 (`config_usuario`). */
    abstract fun configUsuarioDao(): ConfigUsuarioDao

    /** Consultas agregadas de resumo (regras R1, S1, C1 e M1 do data-model.md). */
    abstract fun resumoDao(): ResumoDao

    /** DAO da lista filtrada e paginada (US3). */
    abstract fun lancamentoFiltroDao(): LancamentoFiltroDao

    /** Registro das importações e estado atual para o plano (US4). */
    abstract fun importacaoDao(): ImportacaoDao

    /** Gravação em lote e desfazer da importação (US4). */
    abstract fun gravacaoImportacaoDao(): GravacaoImportacaoDao

    /** Consultas da exportação (US4). */
    abstract fun exportacaoDao(): ExportacaoDao

    /** Exclusão de cadastros com destino e recálculos (US5). */
    abstract fun manutencaoCadastrosDao(): ManutencaoCadastrosDao

    /** Movimento e saldo por conta (US5). */
    abstract fun contaResumoDao(): ContaResumoDao

    /** Cursores, log e marcações da sincronização (US7). */
    abstract fun syncDao(): SyncDao

    /** Pendentes, marcações e reapontamentos do motor de sincronização (US7). */
    abstract fun syncLocalDao(): SyncLocalDao

    /** Backup completo (US8). */
    abstract fun backupDao(): BackupDao
}

/** Cria o banco criptografado com SQLCipher (research R3). */
object DatabaseFactory {
    /** Nome do arquivo do banco no armazenamento interno do app. */
    const val NOME_ARQUIVO = "contacerta.db"

    /**
     * Abre (ou cria) o banco [NOME_ARQUIVO] criptografado com a [chave] do SQLCipher.
     * Carrega a biblioteca nativa `sqlcipher` antes de montar o Room.
     */
    fun criptografado(
        context: Context,
        chave: ByteArray,
    ): ContaCertaDatabase {
        System.loadLibrary("sqlcipher")
        return Room
            .databaseBuilder(context, ContaCertaDatabase::class.java, NOME_ARQUIVO)
            .openHelperFactory(SupportOpenHelperFactory(chave))
            .build()
    }

    /** Banco em memória sem criptografia, só para testes. */
    fun emMemoria(context: Context): ContaCertaDatabase =
        Room
            .inMemoryDatabaseBuilder(context, ContaCertaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
}
