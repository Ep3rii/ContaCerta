package br.app.contacerta.data.sync

import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.time.Instant

/**
 * Conversão entre as entidades locais e o JSON das tabelas da nuvem. Instantes vão como ISO-8601 UTC com
 * milissegundos (o `updated_at` em ms é a base do LWW); datas de lançamento como `aaaa-mm-dd`. Campos só
 * locais (`dirty`, `server_revision`) não são enviados; `user_id` vem do token na nuvem.
 */
@Suppress("TooManyFunctions")
internal object CodecSync {
    /** Instante (epoch ms) → texto ISO-8601 UTC. */
    fun instante(ms: Long): String = Instant.fromEpochMilliseconds(ms).toString()

    /** Texto ISO-8601 (com qualquer fuso) → epoch ms. */
    fun ms(texto: String): Long = Instant.parse(texto).toEpochMilliseconds()

    private fun JsonObject.texto(campo: String): String =
        requireNotNull(this[campo]?.jsonPrimitive?.contentOrNull) {
            "Campo $campo ausente ou com tipo inesperado"
        }

    private fun JsonObject.textoOuNulo(campo: String): String? = (this[campo] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

    private fun JsonObject.longo(campo: String): Long =
        requireNotNull(this[campo]?.jsonPrimitive?.longOrNull) {
            "Campo $campo ausente ou com tipo inesperado"
        }

    private fun JsonObject.inteiro(campo: String): Int =
        requireNotNull(this[campo]?.jsonPrimitive?.intOrNull) {
            "Campo $campo ausente ou com tipo inesperado"
        }

    private fun JsonObject.inteiroOuNulo(campo: String): Int? = (this[campo] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.logico(campo: String): Boolean = this[campo]?.jsonPrimitive?.booleanOrNull ?: false

    /** `revision` atribuída pela nuvem. */
    fun revision(j: JsonObject): Long = j.longo("revision")

    /** Última alteração do registro (epoch ms). */
    fun atualizadoEm(j: JsonObject): Long = ms(j.texto("updated_at"))

    /** `id` do registro (em `config_usuario`, não há id: retorna o `user_id`). */
    fun id(j: JsonObject): String = j.textoOuNulo("id") ?: j.texto("user_id")

    private fun comum(
        updatedAt: Long,
        createdAt: Long,
        deletedAt: Long?,
        deviceId: String,
    ): Map<String, JsonElement> =
        mapOf(
            "created_at" to JsonPrimitive(instante(createdAt)),
            "updated_at" to JsonPrimitive(instante(updatedAt)),
            "deleted_at" to (deletedAt?.let { JsonPrimitive(instante(it)) } ?: JsonNull),
            "device_id" to JsonPrimitive(deviceId),
        )

    private fun JsonObject.deletedAt(): Long? = textoOuNulo("deleted_at")?.let { ms(it) }

    fun json(e: GrupoEntity): JsonObject =
        buildJsonObject {
            put("id", e.id)
            put("nome", e.nome)
            put("nome_norm", e.nomeNorm)
            put("faixa", e.faixa)
            put("arquivado", e.arquivado)
            put("ordem", e.ordem)
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun grupo(j: JsonObject): GrupoEntity =
        GrupoEntity(
            id = j.texto("id"),
            nome = j.texto("nome"),
            nomeNorm = j.texto("nome_norm"),
            faixa = j.texto("faixa"),
            arquivado = j.logico("arquivado"),
            ordem = j.inteiro("ordem"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
        )

    fun json(e: ContaEntity): JsonObject =
        buildJsonObject {
            put("id", e.id)
            put("nome", e.nome)
            put("nome_norm", e.nomeNorm)
            put("tipo", e.tipo)
            put("saldo_inicial", e.saldoInicial)
            put("cor", e.cor)
            put("icone", e.icone)
            put("arquivada", e.arquivada)
            put("ordem", e.ordem)
            // Só quando existem: arquivos de versões antigas não têm estes campos.
            e.diaFechamento?.let { put("dia_fechamento", it) }
            e.diaVencimento?.let { put("dia_vencimento", it) }
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun conta(j: JsonObject): ContaEntity =
        ContaEntity(
            id = j.texto("id"),
            nome = j.texto("nome"),
            nomeNorm = j.texto("nome_norm"),
            tipo = j.texto("tipo"),
            saldoInicial = j.longo("saldo_inicial"),
            cor = j.inteiro("cor"),
            icone = j.texto("icone"),
            arquivada = j.logico("arquivada"),
            ordem = j.inteiro("ordem"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
            diaFechamento = j.inteiroOuNulo("dia_fechamento"),
            diaVencimento = j.inteiroOuNulo("dia_vencimento"),
        )

    fun json(e: CategoriaEntity): JsonObject =
        buildJsonObject {
            put("id", e.id)
            put("nome", e.nome)
            put("nome_norm", e.nomeNorm)
            put("tipo", e.tipo)
            put("grupo_padrao_id", e.grupoPadraoId)
            put("arquivada", e.arquivada)
            put("ordem", e.ordem)
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun categoria(j: JsonObject): CategoriaEntity =
        CategoriaEntity(
            id = j.texto("id"),
            nome = j.texto("nome"),
            nomeNorm = j.texto("nome_norm"),
            tipo = j.texto("tipo"),
            grupoPadraoId = j.textoOuNulo("grupo_padrao_id"),
            arquivada = j.logico("arquivada"),
            ordem = j.inteiro("ordem"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
        )

    fun json(e: SubcategoriaEntity): JsonObject =
        buildJsonObject {
            put("id", e.id)
            put("categoria_id", e.categoriaId)
            put("nome", e.nome)
            put("nome_norm", e.nomeNorm)
            put("arquivada", e.arquivada)
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun subcategoria(j: JsonObject): SubcategoriaEntity =
        SubcategoriaEntity(
            id = j.texto("id"),
            categoriaId = j.texto("categoria_id"),
            nome = j.texto("nome"),
            nomeNorm = j.texto("nome_norm"),
            arquivada = j.logico("arquivada"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
        )

    fun json(e: LancamentoEntity): JsonObject =
        buildJsonObject {
            put("id", e.id)
            put("data", LocalDate.fromEpochDays(e.data).toString())
            put("tipo", e.tipo)
            put("conta_id", e.contaId)
            put("conta_vinculada_id", e.contaVinculadaId)
            put("descricao", e.descricao)
            put("descricao_norm", e.descricaoNorm)
            put("categoria_id", e.categoriaId)
            put("subcategoria_id", e.subcategoriaId)
            put("grupo_id", e.grupoId)
            put("entrada", e.entrada)
            put("saida", e.saida)
            put("transf_entrada", e.transfEntrada)
            put("transf_saida", e.transfSaida)
            put("observacao", e.observacao)
            put("origem", e.origem)
            put("importacao_id", e.importacaoId)
            put("transferencia_id", e.transferenciaId)
            put("eh_transferencia", e.ehTransferencia)
            put("dedupe_key", e.dedupeKey)
            // Só quando existe: arquivos de versões antigas não têm este campo.
            e.repetirDia?.let { put("repetir_dia", it) }
            e.forma?.let { put("forma", it) }
            e.modalidade?.let { put("modalidade", it) }
            e.parcelamentoId?.let { put("parcelamento_id", it) }
            e.parcela?.let { put("parcela", it) }
            e.parcelas?.let { put("parcelas", it) }
            e.repetirAte?.let { put("repetir_ate", LocalDate.fromEpochDays(it).toString()) }
            e.serieId?.let { put("serie_id", it) }
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun lancamento(j: JsonObject): LancamentoEntity =
        LancamentoEntity(
            id = j.texto("id"),
            data = LocalDate.parse(j.texto("data")).toEpochDays().toInt(),
            tipo = j.texto("tipo"),
            contaId = j.texto("conta_id"),
            contaVinculadaId = j.textoOuNulo("conta_vinculada_id"),
            descricao = j.texto("descricao"),
            descricaoNorm = j.texto("descricao_norm"),
            categoriaId = j.texto("categoria_id"),
            subcategoriaId = j.textoOuNulo("subcategoria_id"),
            grupoId = j.texto("grupo_id"),
            entrada = j.longo("entrada"),
            saida = j.longo("saida"),
            transfEntrada = j.longo("transf_entrada"),
            transfSaida = j.longo("transf_saida"),
            observacao = j.textoOuNulo("observacao"),
            origem = j.texto("origem"),
            importacaoId = j.textoOuNulo("importacao_id"),
            transferenciaId = j.textoOuNulo("transferencia_id"),
            ehTransferencia = j.logico("eh_transferencia"),
            dedupeKey = j.texto("dedupe_key"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
            repetirDia = j.inteiroOuNulo("repetir_dia"),
            forma = j.textoOuNulo("forma"),
            modalidade = j.textoOuNulo("modalidade"),
            parcelamentoId = j.textoOuNulo("parcelamento_id"),
            parcela = j.inteiroOuNulo("parcela"),
            parcelas = j.inteiroOuNulo("parcelas"),
            repetirAte = j.textoOuNulo("repetir_ate")?.let { LocalDate.parse(it).toEpochDays().toInt() },
            serieId = j.textoOuNulo("serie_id"),
        )

    fun json(e: ConfigUsuarioEntity): JsonObject =
        buildJsonObject {
            put("meta_necessidades_pct", e.metaNecessidadesPct)
            put("meta_desejos_pct", e.metaDesejosPct)
            put("meta_futuro_pct", e.metaFuturoPct)
            // Nomes das faixas (spec 008): só vão quando a pessoa escolheu um.
            e.nomeNecessidades?.let { put("nome_necessidades", it) }
            e.nomeDesejos?.let { put("nome_desejos", it) }
            e.nomeFuturo?.let { put("nome_futuro", it) }
            comum(e.updatedAt, e.createdAt, e.deletedAt, e.deviceId).forEach { (k, v) -> put(k, v) }
        }

    fun config(j: JsonObject): ConfigUsuarioEntity =
        ConfigUsuarioEntity(
            metaNecessidadesPct = j.inteiro("meta_necessidades_pct"),
            metaDesejosPct = j.inteiro("meta_desejos_pct"),
            metaFuturoPct = j.inteiro("meta_futuro_pct"),
            nomeNecessidades = j.textoOuNulo("nome_necessidades"),
            nomeDesejos = j.textoOuNulo("nome_desejos"),
            nomeFuturo = j.textoOuNulo("nome_futuro"),
            createdAt = ms(j.texto("created_at")),
            updatedAt = ms(j.texto("updated_at")),
            deletedAt = j.deletedAt(),
            deviceId = j.texto("device_id"),
            dirty = false,
            serverRevision = revision(j),
        )
}
