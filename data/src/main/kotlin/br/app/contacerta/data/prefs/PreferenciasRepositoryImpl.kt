package br.app.contacerta.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.model.Tema
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * Preferências deste aparelho em DataStore, conforme data-model.md `Preferências.periodo_mes`,
 * `Preferências.periodo_ano`, `Preferências.periodo_inicio`, `Preferências.periodo_fim`,
 * `Preferências.tema`, `Preferências.bloqueio_ativo`,
 * `Preferências.tempo_bloqueio_s`, `Preferências.ocultar_valores`, `Preferências.device_id` e
 * `Preferências.primeira_abertura_concluida`. Nunca são sincronizadas.
 */
class PreferenciasRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : PreferenciasRepository {
    override val preferencias: Flow<Preferencias> = dataStore.data.map { it.paraDominio() }

    override suspend fun atualizar(transformacao: (Preferencias) -> Preferencias) {
        dataStore.edit { prefs ->
            val novo = sanear(transformacao(prefs.paraDominio()))
            prefs[PERIODO_MES] = novo.periodoMes
            prefs[PERIODO_ANO] = novo.periodoAno
            prefs[PERIODO_INICIO] = novo.periodoInicio?.toString().orEmpty()
            prefs[PERIODO_FIM] = novo.periodoFim?.toString().orEmpty()
            prefs[TEMA] = novo.tema.name
            prefs[BLOQUEIO_ATIVO] = novo.bloqueioAtivo
            prefs[TEMPO_BLOQUEIO_S] = novo.tempoBloqueioS
            prefs[OCULTAR_VALORES] = novo.ocultarValores
            prefs[PRIMEIRA_ABERTURA] = novo.primeiraAberturaConcluida
            if (prefs[DEVICE_ID].isNullOrBlank()) prefs[DEVICE_ID] = novoIdAleatorio()
        }
    }

    /** Identificador deste aparelho; gerado na primeira chamada e nunca alterado. */
    suspend fun deviceId(): String {
        dataStore.data.first()[DEVICE_ID]?.takeIf { it.isNotBlank() }?.let { return it }
        var id = ""
        dataStore.edit { prefs ->
            id = prefs[DEVICE_ID]?.takeIf { it.isNotBlank() } ?: novoIdAleatorio()
            prefs[DEVICE_ID] = id
        }
        return id
    }

    private fun Preferences.paraDominio() =
        Preferencias(
            periodoMes = this[PERIODO_MES] ?: 0,
            periodoAno = this[PERIODO_ANO] ?: 0,
            periodoInicio = this[PERIODO_INICIO]?.let { LocalDate.Formats.ISO.parseOrNull(it) },
            periodoFim = this[PERIODO_FIM]?.let { LocalDate.Formats.ISO.parseOrNull(it) },
            tema = this[TEMA]?.let { runCatching { Tema.valueOf(it) }.getOrNull() } ?: Tema.SISTEMA,
            bloqueioAtivo = this[BLOQUEIO_ATIVO] ?: false,
            tempoBloqueioS = this[TEMPO_BLOQUEIO_S] ?: Preferencias.TEMPO_BLOQUEIO_PADRAO_S,
            ocultarValores = this[OCULTAR_VALORES] ?: false,
            deviceId = this[DEVICE_ID].orEmpty(),
            primeiraAberturaConcluida = this[PRIMEIRA_ABERTURA] ?: false,
        )

    private fun sanear(p: Preferencias): Preferencias =
        p.copy(
            periodoMes = p.periodoMes.coerceIn(0, MESES),
            tempoBloqueioS =
                if (p.tempoBloqueioS in Preferencias.TEMPOS_BLOQUEIO_S) {
                    p.tempoBloqueioS
                } else {
                    Preferencias.TEMPO_BLOQUEIO_PADRAO_S
                },
        )

    private companion object {
        const val MESES = 12
        val PERIODO_MES = intPreferencesKey("periodo_mes")
        val PERIODO_ANO = intPreferencesKey("periodo_ano")
        val PERIODO_INICIO = stringPreferencesKey("periodo_inicio")
        val PERIODO_FIM = stringPreferencesKey("periodo_fim")
        val TEMA = stringPreferencesKey("tema")
        val BLOQUEIO_ATIVO = booleanPreferencesKey("bloqueio_ativo")
        val TEMPO_BLOQUEIO_S = intPreferencesKey("tempo_bloqueio_s")
        val OCULTAR_VALORES = booleanPreferencesKey("ocultar_valores")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val PRIMEIRA_ABERTURA = booleanPreferencesKey("primeira_abertura_concluida")
    }
}
