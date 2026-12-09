package br.app.contacerta.data.arquivonuvem

import kotlinx.coroutines.flow.Flow

/** Onde o [VinculoNuvem] fica guardado; os testes usam uma versão em memória. */
interface VinculoRepository {
    /** Vínculo atual, ou `null` com a sincronização desligada. */
    suspend fun obter(): VinculoNuvem?

    /** Vínculo atual e cada mudança dele. */
    fun observar(): Flow<VinculoNuvem?>

    /** Grava ou substitui o vínculo. */
    suspend fun salvar(vinculo: VinculoNuvem)

    /** Remove o vínculo deste aparelho; o arquivo na nuvem não é alterado. */
    suspend fun apagar()
}
