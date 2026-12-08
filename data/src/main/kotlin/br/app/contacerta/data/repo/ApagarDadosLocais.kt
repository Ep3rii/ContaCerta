package br.app.contacerta.data.repo

import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.sync.ProvedorAuth
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Apagar todos os dados deste aparelho" (FR-035a, US8-6): esvazia o banco (lançamentos, cadastros, metas,
 * importações, cursores e log), volta as preferências ao padrão mantendo o `device_id` e encerra a sessão
 * só neste aparelho. Não chama a nuvem: funciona sem conta e offline, e os dados na nuvem continuam lá.
 */
class ApagarDadosLocais(
    private val db: ContaCertaDatabase,
    private val preferencias: PreferenciasRepository,
    private val provedor: ProvedorAuth,
    private val vinculos: VinculoRepository,
) {
    /** Executa a limpeza; o app volta à primeira abertura. */
    suspend fun apagar() {
        provedor.encerrarSessaoLocal()
        vinculos.apagar() // desliga a sincronização por arquivo; o arquivo na nuvem é mantido (spec 002)
        withContext(Dispatchers.IO) { db.clearAllTables() }
        // `device_id` é preservado pelo repositório de preferências.
        preferencias.atualizar { Preferencias() }
    }
}
