package br.app.contacerta.data.repo

import android.content.SharedPreferences
import br.app.contacerta.domain.importacao.CampoPlanilha
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.OrdemData
import br.app.contacerta.domain.importacao.SentidoDoValor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * [MapeamentosSalvos] em SharedPreferences, como JSON. Guarda só títulos de colunas e escolhas, nunca valores da
 * planilha. Um ajuste ilegível (versão futura, arquivo corrompido) é ignorado.
 */
class MapeamentosSalvosPrefs(
    private val prefs: SharedPreferences,
) : MapeamentosSalvos {
    override suspend fun obter(assinatura: String): MapeamentoManual? =
        withContext(Dispatchers.IO) { prefs.getString(assinatura, null)?.let(::decodificar) }

    override suspend fun salvar(
        assinatura: String,
        mapeamento: MapeamentoManual,
    ) {
        withContext(Dispatchers.IO) { prefs.edit().putString(assinatura, codificar(mapeamento)).apply() }
    }

    companion object {
        /** Mapeamento como JSON. */
        fun codificar(m: MapeamentoManual): String =
            buildJsonObject {
                m.linhaCabecalho?.let { put("cabecalho", it) }
                put("colunas", JsonObject(m.colunas.entries.associate { (i, c) -> i.toString() to JsonPrimitive(c.name) }))
                put("ordem", m.ordem.name)
                put("positivo", m.positivo.name)
                put("ingles", m.ingles)
                m.conta?.let { put("conta", it) }
            }.toString()

        /** Mapeamento lido do JSON, ou `null` se ilegível. */
        fun decodificar(texto: String): MapeamentoManual? =
            runCatching {
                val j = Json.parseToJsonElement(texto).jsonObject
                MapeamentoManual(
                    linhaCabecalho = j["cabecalho"]?.jsonPrimitive?.intOrNull,
                    colunas =
                        j.getValue("colunas").jsonObject.entries.associate { (i, c) ->
                            i.toInt() to
                                CampoPlanilha.valueOf(c.jsonPrimitive.content)
                        },
                    ordem = OrdemData.valueOf(j.getValue("ordem").jsonPrimitive.content),
                    positivo = SentidoDoValor.valueOf(j.getValue("positivo").jsonPrimitive.content),
                    ingles = j["ingles"]?.jsonPrimitive?.booleanOrNull == true,
                    conta = j["conta"]?.jsonPrimitive?.contentOrNull,
                )
            }.getOrNull()
    }
}
