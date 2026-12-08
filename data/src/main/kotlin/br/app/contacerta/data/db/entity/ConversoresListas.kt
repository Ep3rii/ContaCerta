package br.app.contacerta.data.db.entity

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/** Conversão de listas de texto para JSON nas colunas de [ImportacaoEntity]. */
class ConversoresListas {
    /** Lista → JSON (ex.: `["a","b"]`). */
    @TypeConverter
    fun paraJson(lista: List<String>): String = Json.encodeToString(lista)

    /** JSON → lista. */
    @TypeConverter
    fun deJson(json: String): List<String> = Json.decodeFromString(json)
}
