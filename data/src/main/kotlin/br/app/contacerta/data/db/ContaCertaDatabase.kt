package br.app.contacerta.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import br.app.contacerta.data.db.dao.CategoriaDao
import br.app.contacerta.data.db.dao.ConfigUsuarioDao
import br.app.contacerta.data.db.dao.ContaDao
import br.app.contacerta.data.db.dao.GrupoDao
import br.app.contacerta.data.db.dao.LancamentoDao
import br.app.contacerta.data.db.dao.LancamentoFiltroDao
import br.app.contacerta.data.db.dao.ResumoDao
import br.app.contacerta.data.db.dao.SubcategoriaDao
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Banco local, fonte de verdade do aparelho (Princípio I). Versão 1 = fundação. */
@Database(
    entities = [
        ContaEntity::class,
        GrupoEntity::class,
        CategoriaEntity::class,
        SubcategoriaEntity::class,
        LancamentoEntity::class,
        ConfigUsuarioEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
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
