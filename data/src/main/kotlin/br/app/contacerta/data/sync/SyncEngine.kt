package br.app.contacerta.data.sync

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.db.entity.SyncLogEntity
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.sync.DecisaoPull
import br.app.contacerta.domain.sync.RegrasSync
import br.app.contacerta.domain.sync.Versao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.io.IOException

/** Resultado de um ciclo de sincronização. */
sealed interface ResultadoSync {
    /** Ciclo completo: tudo enviado e recebido. */
    data object Sucesso : ResultadoSync

    /** Falhou; [codigo] é técnico (sem conteúdo do usuário) e vai para o `SyncLog`. */
    data class Falha(
        val codigo: String,
    ) : ResultadoSync
}

/**
 * Motor de sincronização (contracts/sync-protocol.md, research R7). Um ciclo por vez ([Mutex]):
 * 1. **Push** por tabela, na ordem de [TabelaSync], em lotes de até [LOTE]; os dois lados de uma transferência
 *    vão no mesmo lote. "Enviado" só é marcado se o `updated_at` não mudou durante o envio.
 * 2. **Conflito de nome** (409) → mescla por nome: o cadastro da nuvem vence, as referências locais são
 *    reapontadas e o cadastro local é apagado (nunca existiu na nuvem); o lote é reenviado.
 * 3. **Pull** por tabela a partir do cursor (`revision`), aplicado em transação com LWW e tombstone definitivo.
 */
class SyncEngine(
    private val db: ContaCertaDatabase,
    private val remoto: RemotoSync,
    private val meta: MetadadosEscrita,
) {
    private val mutex = Mutex()
    private val _emAndamento = MutableStateFlow(false)

    /** `true` enquanto um ciclo roda (indicador "Sincronizando…" — FR-031). */
    val emAndamento: StateFlow<Boolean> = _emAndamento.asStateFlow()

    /** O pull gerou alterações locais que precisam subir ainda neste ciclo (tombstone reemitido). */
    private var reenviar = false
    private val local get() = db.syncLocalDao()

    /** Roda um ciclo completo (ou só o pull) e registra o resultado no `SyncLog`. */
    suspend fun sincronizar(apenasPull: Boolean = false): ResultadoSync =
        mutex.withLock {
            _emAndamento.value = true
            val resultado =
                try {
                    reenviar = false
                    if (!apenasPull) TabelaSync.entries.forEach { push(it) }
                    TabelaSync.entries.forEach { pull(it) }
                    if (reenviar) TabelaSync.entries.forEach { push(it) }
                    ResultadoSync.Sucesso
                } catch (e: SessaoExpiradaException) {
                    Timber.w(e, "Sincronização: sessão expirada")
                    ResultadoSync.Falha(CODIGO_SESSAO)
                } catch (e: FalhaRemotaException) {
                    Timber.w(e, "Sincronização: falha remota")
                    ResultadoSync.Falha(e.codigo)
                } catch (e: ConflitoUnicidadeException) {
                    Timber.w(e, "Sincronização: conflito não resolvido")
                    ResultadoSync.Falha(CODIGO_CONFLITO)
                } catch (e: IOException) {
                    Timber.w(e, "Sincronização: sem rede")
                    ResultadoSync.Falha(CODIGO_SEM_REDE)
                } catch (e: IllegalArgumentException) {
                    // Resposta em formato inesperado (ex.: SerializationException): nunca derruba o app.
                    Timber.e(e, "Sincronização: resposta inválida")
                    ResultadoSync.Falha(CODIGO_RESPOSTA_INVALIDA)
                } finally {
                    _emAndamento.value = false
                }
            db.syncDao().registrar(
                SyncLogEntity(
                    instante = meta.agora(),
                    resultado = if (resultado is ResultadoSync.Sucesso) "SUCESSO" else "ERRO",
                    codigoErro = (resultado as? ResultadoSync.Falha)?.codigo,
                ),
            )
            resultado
        }

    // ---------------------------------------------------------------- push

    private suspend fun push(tabela: TabelaSync) {
        var tentativas = 0
        var lote = pendentes(tabela)
        while (lote.isNotEmpty()) {
            tentativas++
            val enviado = enviarOuMesclar(tabela, lote, tentativas)
            // Se tudo mudou durante o envio, o próximo ciclo reenvia; evita laço infinito.
            if (enviado && tentativas > MAX_LOTES) return
            lote = pendentes(tabela)
        }
    }

    /** `false` se houve nome repetido e os cadastros foram mesclados: o lote precisa ser montado de novo. */
    private suspend fun enviarOuMesclar(
        tabela: TabelaSync,
        lote: List<Pendente>,
        tentativa: Int,
    ): Boolean {
        try {
            remoto.enviar(tabela, lote.map { it.json })
        } catch (e: ConflitoUnicidadeException) {
            if (tentativa > MAX_MESCLAS || !mesclarConflitos(tabela, lote)) throw e
            return false
        }
        db.withTransaction { lote.forEach { it.marcarEnviado() } }
        return true
    }

    /** Registro pendente com o JSON a enviar e a marcação de "enviado". */
    private class Pendente(
        val json: JsonObject,
        /** Nome usado na mescla; `null` se o cadastro está excluído (exclusão nunca é mesclada) ou não tem nome único. */
        val nomeNorm: String? = null,
        val categoriaId: String? = null,
        val id: String,
        val marcarEnviado: suspend () -> Unit,
    )

    private suspend fun pendentes(tabela: TabelaSync): List<Pendente> =
        when (tabela) {
            TabelaSync.GRUPOS ->
                local.gruposPendentes(LOTE).map { e ->
                    Pendente(
                        CodecSync.json(e),
                        e.nomeNorm.takeIf {
                            e.deletedAt == null
                        },
                        null,
                        e.id,
                    ) { local.grupoEnviado(e.id, e.updatedAt) }
                }
            TabelaSync.CONTAS ->
                local.contasPendentes(LOTE).map { e ->
                    Pendente(
                        CodecSync.json(e),
                        e.nomeNorm.takeIf {
                            e.deletedAt == null
                        },
                        null,
                        e.id,
                    ) { local.contaEnviada(e.id, e.updatedAt) }
                }
            TabelaSync.CATEGORIAS ->
                local.categoriasPendentes(LOTE).map { e ->
                    Pendente(
                        CodecSync.json(e),
                        e.nomeNorm.takeIf {
                            e.deletedAt == null
                        },
                        null,
                        e.id,
                    ) { local.categoriaEnviada(e.id, e.updatedAt) }
                }
            TabelaSync.SUBCATEGORIAS ->
                local.subcategoriasPendentes(LOTE).map { e ->
                    Pendente(
                        CodecSync.json(e),
                        e.nomeNorm.takeIf {
                            e.deletedAt == null
                        },
                        e.categoriaId,
                        e.id,
                    ) { local.subcategoriaEnviada(e.id, e.updatedAt) }
                }
            TabelaSync.LANCAMENTOS ->
                lancamentosComPares().map { e ->
                    Pendente(CodecSync.json(e), id = e.id) { local.lancamentoEnviado(e.id, e.updatedAt) }
                }
            TabelaSync.CONFIG_USUARIO ->
                local.configPendente().map { e ->
                    Pendente(CodecSync.json(e), id = "config") { local.configEnviada(e.updatedAt) }
                }
        }

    /** Pendentes mais o outro lado de cada transferência, para o par ir no mesmo lote (FR-001a). */
    private suspend fun lancamentosComPares(): List<LancamentoEntity> {
        val lote = local.lancamentosPendentes(LOTE)
        val porId = LinkedHashMap<String, LancamentoEntity>()
        lote.forEach { porId[it.id] = it }
        lote.mapNotNull { it.transferenciaId }.distinct().forEach { tid -> local.ladosDoPar(tid).forEach { porId.putIfAbsent(it.id, it) } }
        return porId.values.toList()
    }

    // ---------------------------------------------------------------- mescla por nome (FR-030a)

    /** Mescla os cadastros do lote cujo nome já existe ativo na nuvem. Retorna `false` se nenhum foi mesclado. */
    private suspend fun mesclarConflitos(
        tabela: TabelaSync,
        lote: List<Pendente>,
    ): Boolean {
        if (!tabela.temNomeUnico) return false
        var mesclou = false
        for ((p, nome) in lote.mapNotNull { p -> p.nomeNorm?.let { p to it } }) {
            val existente = remoto.buscarAtivoPorNome(tabela, nome, p.categoriaId)
            if (existente != null && CodecSync.id(existente) != p.id) {
                mesclar(tabela, p.id, existente)
                mesclou = true
            }
        }
        return mesclou
    }

    private suspend fun mesclar(
        tabela: TabelaSync,
        idLocal: String,
        remotoJson: JsonObject,
    ) {
        val idRemoto = CodecSync.id(remotoJson)
        val agora = meta.agora()
        val aparelho = meta.deviceId()
        db.withTransaction {
            when (tabela) {
                TabelaSync.GRUPOS -> {
                    db.grupoDao().upsert(CodecSync.grupo(remotoJson))
                    local.reapontarGrupoEmLancamentos(idLocal, idRemoto, agora, aparelho)
                    local.reapontarGrupoEmCategorias(idLocal, idRemoto, agora, aparelho)
                    local.apagarGrupo(idLocal)
                }
                TabelaSync.CONTAS -> {
                    db.contaDao().upsert(CodecSync.conta(remotoJson))
                    local.reapontarConta(idLocal, idRemoto, agora, aparelho)
                    local.apagarConta(idLocal)
                }
                TabelaSync.CATEGORIAS -> {
                    db.categoriaDao().upsert(CodecSync.categoria(remotoJson))
                    local.reapontarCategoriaEmLancamentos(idLocal, idRemoto, agora, aparelho)
                    local.reapontarCategoriaEmSubcategorias(idLocal, idRemoto, agora, aparelho)
                    local.apagarCategoria(idLocal)
                }
                TabelaSync.SUBCATEGORIAS -> {
                    db.subcategoriaDao().upsert(CodecSync.subcategoria(remotoJson))
                    local.reapontarSubcategoria(idLocal, idRemoto, agora, aparelho)
                    local.apagarSubcategoria(idLocal)
                }
                TabelaSync.LANCAMENTOS, TabelaSync.CONFIG_USUARIO -> Unit
            }
        }
        Timber.i("Cadastro mesclado por nome em %s", tabela.nome)
    }

    // ---------------------------------------------------------------- pull

    private suspend fun pull(tabela: TabelaSync) {
        var cursor = db.syncDao().cursor(tabela.nome)
        while (true) {
            val recebidos = remoto.receber(tabela, cursor, LOTE_PULL)
            if (recebidos.isEmpty()) return
            db.withTransaction {
                recebidos.forEach { aplicar(tabela, it) }
                cursor = recebidos.maxOf { CodecSync.revision(it) }
                db.syncDao().gravarCursor(SyncCursorEntity(tabela.nome, cursor))
            }
            if (recebidos.size < LOTE_PULL) return
        }
    }

    private suspend fun aplicar(
        tabela: TabelaSync,
        j: JsonObject,
    ) {
        val id = CodecSync.id(j)
        when (tabela) {
            TabelaSync.GRUPOS ->
                aplicar(CodecSync.grupo(j), db.grupoDao().obter(id), GrupoEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.grupoDao().upsert(it)
                }
            TabelaSync.CONTAS ->
                aplicar(CodecSync.conta(j), db.contaDao().obter(id), ContaEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.contaDao().upsert(it)
                }
            TabelaSync.CATEGORIAS ->
                aplicar(CodecSync.categoria(j), db.categoriaDao().obter(id), CategoriaEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.categoriaDao().upsert(it)
                }
            TabelaSync.SUBCATEGORIAS ->
                aplicar(
                    CodecSync.subcategoria(j),
                    db.subcategoriaDao().obter(id),
                    SubcategoriaEntity::versao,
                    { it.dirty },
                    { e, t -> e.copy(dirty = true, updatedAt = t) },
                ) { db.subcategoriaDao().upsert(it) }
            TabelaSync.LANCAMENTOS ->
                aplicar(
                    CodecSync.lancamento(j),
                    db.lancamentoDao().obter(id),
                    LancamentoEntity::versao,
                    { it.dirty },
                    { e, t -> e.copy(dirty = true, updatedAt = t) },
                ) { db.lancamentoDao().upsert(it) }
            TabelaSync.CONFIG_USUARIO -> {
                val remoto = CodecSync.config(j)
                val atual = db.configUsuarioDao().obter()
                val versaoLocal = atual?.let { Versao(it.updatedAt, it.deviceId, it.deletedAt != null) }
                val decisao =
                    RegrasSync.decidir(
                        versaoLocal,
                        atual?.dirty == true,
                        Versao(
                            remoto.updatedAt,
                            remoto.deviceId,
                            remoto.deletedAt != null,
                        ),
                    )
                if (decisao != DecisaoPull.MANTER_LOCAL) db.configUsuarioDao().upsert(remoto)
            }
        }
    }

    /**
     * Aplica um registro recebido com a regra LWW. Se o registro está excluído aqui e chega ativo da nuvem (a
     * exclusão perdeu pelo relógio), o tombstone vence: ele é reemitido com `updated_at` posterior ao remoto e
     * reenviado no mesmo ciclo, para todos os aparelhos convergirem para "excluído" (FR-030).
     */
    private suspend fun <E> aplicar(
        remoto: E,
        atual: E?,
        versao: (E) -> Versao,
        pendente: (E) -> Boolean,
        reemitir: (E, Long) -> E,
        gravar: suspend (E) -> Unit,
    ) {
        val vRemota = versao(remoto)
        val vLocal = atual?.let(versao)
        if (atual != null && vLocal?.excluido == true && !vRemota.excluido) {
            gravar(reemitir(atual, maxOf(meta.agora(), vRemota.updatedAt + 1)))
            reenviar = true
            return
        }
        when (RegrasSync.decidir(vLocal, atual?.let(pendente) ?: false, vRemota)) {
            DecisaoPull.INSERIR, DecisaoPull.SUBSTITUIR -> gravar(remoto)
            DecisaoPull.MANTER_LOCAL -> Unit
        }
    }

    companion object {
        /** Tamanho dos lotes de envio. */
        const val LOTE = 500

        /** Tamanho das páginas do pull. */
        const val LOTE_PULL = 1000
        private const val MAX_MESCLAS = 20
        private const val MAX_LOTES = 1_000

        /** Códigos técnicos gravados no `SyncLog`. */
        const val CODIGO_SESSAO = "sessao_expirada"
        const val CODIGO_SEM_REDE = "sem_rede"

        /** Resposta da nuvem em formato inesperado. */
        const val CODIGO_RESPOSTA_INVALIDA = "resposta_invalida"
        const val CODIGO_CONFLITO = "conflito_nao_resolvido"
    }
}

private fun GrupoEntity.versao() = Versao(updatedAt, deviceId, deletedAt != null)

private fun ContaEntity.versao() = Versao(updatedAt, deviceId, deletedAt != null)

private fun CategoriaEntity.versao() = Versao(updatedAt, deviceId, deletedAt != null)

private fun SubcategoriaEntity.versao() = Versao(updatedAt, deviceId, deletedAt != null)

private fun LancamentoEntity.versao() = Versao(updatedAt, deviceId, deletedAt != null)

/** Texto de um campo JSON, ou `null`. */
internal fun JsonObject.campo(nome: String): String? = this[nome]?.jsonPrimitive?.contentOrNull
