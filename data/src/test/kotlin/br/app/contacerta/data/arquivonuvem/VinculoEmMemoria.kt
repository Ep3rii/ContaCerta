package br.app.contacerta.data.arquivonuvem

/** Vínculo em memória (o Android Keystore não existe nos testes de JVM). */
class VinculoEmMemoria : VinculoRepository {
    private var atual: VinculoNuvem? = null

    override suspend fun obter() = atual

    override suspend fun salvar(vinculo: VinculoNuvem) {
        atual = vinculo
    }

    override suspend fun apagar() {
        atual = null
    }
}
