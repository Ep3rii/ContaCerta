package br.app.contacerta.data.db

import android.content.Context
import androidx.room.Room
import br.app.contacerta.data.escrita.RelogioDeGravacao
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Cria o banco criptografado com SQLCipher (research R3). */
object DatabaseFactory {
    /** Nome do arquivo do banco no armazenamento interno do app. */
    const val NOME_ARQUIVO = "contacerta.db"

    /**
     * Abre (ou cria) o banco [NOME_ARQUIVO] criptografado com a [chave] do SQLCipher.
     * O [relogio] das gravações parte do que já está no banco.
     * Carrega a biblioteca nativa `sqlcipher` antes de montar o Room.
     */
    fun criptografado(
        context: Context,
        chave: ByteArray,
        relogio: RelogioDeGravacao = RelogioDeGravacao(),
    ): ContaCertaDatabase {
        System.loadLibrary("sqlcipher")
        return Room
            .databaseBuilder(context, ContaCertaDatabase::class.java, NOME_ARQUIVO)
            .openHelperFactory(SupportOpenHelperFactory(chave))
            .addCallback(RelogioDoBanco(relogio))
            .build()
    }

    /** Banco em memória sem criptografia, só para testes. */
    fun emMemoria(context: Context): ContaCertaDatabase =
        Room
            .inMemoryDatabaseBuilder(context, ContaCertaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
}
