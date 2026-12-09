package br.app.contacerta.data.arquivonuvem

import androidx.room.withTransaction
import br.app.contacerta.data.backup.ConteudoBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.log.RegistroDeEventos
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
     * @throws ExclusaoEmMassaException se [decisao] for perguntar e muitos lançamentos fossem apagados; nada muda.
     */
    suspend fun juntar(
        conteudo: ConteudoBackup,
        decisao: DecisaoExclusao,
    ): Boolean =
        db.withTransaction {
            meta.avancarPara(ultimaAlteracao(conteudo))
            if (decisao == DecisaoExclusao.MANTER) manterOsDaqui(conteudo)
            val antes = db.recuperacaoDao().idsAtivos().toSet()
            db.syncDao().marcarTudoParaEnvio()
            db.syncDao().limparCursores()
            val arquivo = RemotoEmMemoria(conteudo)
            val motor = SyncEngine(db, arquivo, meta)
            exigirSucesso(motor.sincronizar(apenasPull = true))
            if (decisao == DecisaoExclusao.PERGUNTAR) recusarExclusaoEmMassa(antes)
            db.reparoDeReferenciasDao().reparar(meta.agora(), meta.deviceId())
            exigirSucesso(motor.sincronizar())
            arquivo.mudou
        }

    /** Como [juntar], ao ligar o aparelho: se o arquivo apagaria muitos lançamentos, os daqui ficam. */
    suspend fun juntarAoLigar(conteudo: ConteudoBackup): Boolean =
        try {
            juntar(conteudo, DecisaoExclusao.PERGUNTAR)
        } catch (e: ExclusaoEmMassaException) {
            RegistroDeEventos.aviso("arquivo_sincronizacao_mantidos_ao_ligar", e)
            juntar(conteudo, DecisaoExclusao.MANTER)
        }

    private fun ultimaAlteracao(c: ConteudoBackup): Long =
        listOf(
            c.grupos.maxOfOrNull { it.updatedAt },
            c.contas.maxOfOrNull { it.updatedAt },
            c.categorias.maxOfOrNull { it.updatedAt },
            c.subcategorias.maxOfOrNull { it.updatedAt },
            c.lancamentos.maxOfOrNull { it.updatedAt },
            c.config?.updatedAt,
        ).maxOf { it ?: 0 }

    /** Regrava como alteração de agora o que está ativo aqui e excluído no arquivo: assim, a versão daqui vence. */
    private suspend fun manterOsDaqui(conteudo: ConteudoBackup) {
        val excluidos = conteudo.lancamentos.filter { it.deletedAt != null }.map { it.id }
        excluidos.chunked(LOTE_IDS).forEach { db.recuperacaoDao().confirmarAtivos(it, meta.agora(), meta.deviceId()) }
    }

    private suspend fun recusarExclusaoEmMassa(antes: Set<String>) {
        val perdidos = (antes - db.recuperacaoDao().idsAtivos().toSet()).size
        if (perdidos >= MINIMO_EM_MASSA && perdidos * PARTE_EM_MASSA >= antes.size) throw ExclusaoEmMassaException(perdidos)
    }

    private fun exigirSucesso(resultado: ResultadoSync) {
        if (resultado is ResultadoSync.Falha) {
            throw IOException(
                "Dados do arquivo não foram juntados ao aparelho: codigo=${resultado.codigo}",
            )
        }
    }

    private companion object {
        const val LOTE_IDS = 500

        /** A partir de 5 lançamentos que sejam pelo menos um quarto do total. */
        const val MINIMO_EM_MASSA = 5
        const val PARTE_EM_MASSA = 4
    }
}
