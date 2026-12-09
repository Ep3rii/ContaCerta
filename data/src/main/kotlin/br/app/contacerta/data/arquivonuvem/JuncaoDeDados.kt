package br.app.contacerta.data.arquivonuvem

import androidx.room.withTransaction
import br.app.contacerta.data.backup.ConteudoBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.sync.RemotoEmMemoria
import br.app.contacerta.data.sync.ResultadoSync
import br.app.contacerta.data.sync.SyncEngine
import java.io.IOException

/** Junta o conteúdo do arquivo de sincronização ao banco deste aparelho. */
internal class JuncaoDeDados(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) {
    /**
     * Junta [conteudo] ao banco com as regras de conflito do [SyncEngine], numa transação só (FR-013). Recebe antes de
     * enviar: sem isso, a versão antiga de um cadastro já renomeado em outro aparelho pareceria um cadastro novo com nome
     * repetido. Devolve `true` se este aparelho tem algo que falta no arquivo.
     */
    suspend fun juntar(conteudo: ConteudoBackup): Boolean =
        db.withTransaction {
            db.syncDao().marcarTudoParaEnvio()
            db.syncDao().limparCursores()
            val arquivo = RemotoEmMemoria(conteudo)
            val motor = SyncEngine(db, arquivo, meta)
            exigirSucesso(motor.sincronizar(apenasPull = true))
            db.reparoDeReferenciasDao().reparar(meta.agora(), meta.deviceId())
            exigirSucesso(motor.sincronizar())
            arquivo.mudou
        }

    private fun exigirSucesso(resultado: ResultadoSync) {
        if (resultado is ResultadoSync.Falha) {
            throw IOException(
                "Dados do arquivo não foram juntados ao aparelho: codigo=${resultado.codigo}",
            )
        }
    }
}
