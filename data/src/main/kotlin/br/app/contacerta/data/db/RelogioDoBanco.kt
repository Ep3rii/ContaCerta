package br.app.contacerta.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import br.app.contacerta.data.escrita.RelogioDeGravacao

/** Ao abrir o banco, o [relogio] parte da alteração mais recente já gravada, mesmo que o relógio do aparelho atrase. */
class RelogioDoBanco(
    private val relogio: RelogioDeGravacao,
) : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) {
        TABELAS.forEach { relogio.avancarPara(ultimaAlteracao(db, it)) }
    }

    private fun ultimaAlteracao(
        db: SupportSQLiteDatabase,
        tabela: String,
    ): Long = db.query("SELECT MAX(updated_at) FROM $tabela").use { if (it.moveToFirst()) it.getLong(0) else 0 }

    private companion object {
        val TABELAS = listOf("grupos", "contas", "categorias", "subcategorias", "lancamentos", "config_usuario")
    }
}
