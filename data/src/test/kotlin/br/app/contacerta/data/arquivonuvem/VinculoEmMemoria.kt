package br.app.contacerta.data.arquivonuvem

import kotlinx.coroutines.flow.MutableStateFlow

/** Vínculo em memória (o Android Keystore não existe nos testes de JVM). */
class VinculoEmMemoria : VinculoRepository {
    private val atual = MutableStateFlow<VinculoNuvem?>(null)

    override fun observar() = atual

    override suspend fun obter() = atual.value

    override suspend fun salvar(vinculo: VinculoNuvem) {
        atual.value = vinculo
    }

    override suspend fun apagar() {
        atual.value = null
    }
}
