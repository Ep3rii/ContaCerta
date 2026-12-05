package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/**
 * Registro local de uma importação (data-model.md › Dados locais › Importacao). Nunca sincronizado. Guarda os
 * ids dos cadastros criados para o "Desfazer última importação" (FR-023a). Listas são gravadas em JSON.
 */
@Entity(tableName = "importacoes")
data class ImportacaoEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "nome_arquivo") val nomeArquivo: String,
    @ColumnInfo(name = "iniciada_em") val iniciadaEm: Long,
    val modo: String,
    @ColumnInfo(name = "abas_lidas") val abasLidas: List<String>,
    @ColumnInfo(name = "abas_ignoradas") val abasIgnoradas: List<String>,
    val importados: Int,
    val duplicados: Int,
    @ColumnInfo(name = "sem_data") val semData: Int,
    @ColumnInfo(name = "sem_valor") val semValor: Int,
    @ColumnInfo(name = "contas_criadas") val contasCriadas: List<String>,
    @ColumnInfo(name = "categorias_criadas") val categoriasCriadas: List<String>,
    @ColumnInfo(name = "subcategorias_criadas") val subcategoriasCriadas: List<String>,
    @ColumnInfo(name = "grupos_criados") val gruposCriados: List<String>,
    val desfeita: Boolean = false,
)

/** Conversão de listas de texto para JSON nas colunas de [ImportacaoEntity]. */
class ConversoresListas {
    /** Lista → JSON (ex.: `["a","b"]`). */
    @TypeConverter
    fun paraJson(lista: List<String>): String = Json.encodeToString(lista)

    /** JSON → lista. */
    @TypeConverter
    fun deJson(json: String): List<String> = Json.decodeFromString(json)
}
