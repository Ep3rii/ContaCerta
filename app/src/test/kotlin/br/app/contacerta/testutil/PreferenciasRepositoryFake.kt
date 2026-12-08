package br.app.contacerta.testutil

import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class PreferenciasRepositoryFake : PreferenciasRepository {
    val estado = MutableStateFlow(Preferencias(primeiraAberturaConcluida = true))
    override val preferencias: Flow<Preferencias> = estado

    override suspend fun atualizar(transformacao: (Preferencias) -> Preferencias) {
        estado.value = transformacao(estado.value)
    }
}
