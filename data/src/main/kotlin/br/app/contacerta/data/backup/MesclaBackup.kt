package br.app.contacerta.data.backup

import br.app.contacerta.data.db.dao.BackupDao

/**
 * Modo "Mesclar" (FR-025a, US8-3): cadastros com o mesmo nome normalizado são mesclados no do aparelho
 * (regra U1) e as referências do backup são reapontadas; lançamentos já existentes (mesmo `id` ou mesma
 * `dedupe_key`) são ignorados, e os pares de transferência entram ou ficam de fora juntos. Registros
 * excluídos do backup e as metas não são aplicados.
 */
internal class MesclaBackup(
    private val dao: BackupDao,
    private val agora: Long,
    private val aparelho: String,
) {
    private val mapa = mutableMapOf<String, String>()

    private fun id(original: String) = mapa[original] ?: original

    private fun idOuNulo(original: String?) = original?.let(::id)

    suspend fun mesclar(b: ConteudoBackup): ResultadoRestauracao {
        mesclarCadastros(b)
        val locais = dao.lancamentos()
        // O que foi excluído aqui volta: a pessoa está restaurando justamente para recuperar.
        val ids = locais.filter { it.deletedAt == null }.map { it.id }.toSet()
        val chaves = locais.filter { it.deletedAt == null }.map { it.dedupeKey }.toSet()
        val ativos = b.lancamentos.filter { it.deletedAt == null }
        val grupos = ativos.groupBy { it.transferenciaId ?: it.id }.values
        val novos = grupos.filter { grupo -> grupo.none { it.id in ids || it.dedupeKey in chaves } }.flatten()
        dao.gravarLancamentos(
            novos.map {
                it.copy(
                    contaId = id(it.contaId),
                    contaVinculadaId = idOuNulo(it.contaVinculadaId),
                    categoriaId = id(it.categoriaId),
                    subcategoriaId = idOuNulo(it.subcategoriaId),
                    grupoId = id(it.grupoId),
                    updatedAt = agora,
                    deviceId = aparelho,
                    dirty = true,
                    serverRevision = null,
                )
            },
        )
        return ResultadoRestauracao(novos.size, ativos.size - novos.size)
    }

    /**
     * Cadastros do backup ainda ausentes (por id) e sem um homônimo ativo no aparelho: os homônimos viram
     * entradas do mapa de reapontamento e os demais voltam [ajustados] para gravar.
     */
    private fun <E> novos(
        backup: List<E>,
        locais: List<E>,
        id: (E) -> String,
        ativo: (E) -> Boolean,
        chave: (E) -> Any,
        ajustar: (E) -> E,
    ): List<E> {
        val porChave = locais.filter(ativo).associateBy(chave)
        val ids = locais.filter(ativo).map(id).toSet()
        return backup.filter { ativo(it) && id(it) !in ids }.mapNotNull { e ->
            val local = porChave[chave(e)]
            if (local != null) mapa[id(e)] = id(local)
            if (local == null) ajustar(e) else null
        }
    }

    private suspend fun mesclarCadastros(b: ConteudoBackup) {
        dao.gravarGrupos(
            novos(b.grupos, dao.grupos(), { it.id }, { it.deletedAt == null }, { it.nomeNorm }) {
                it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null)
            },
        )
        dao.gravarContas(
            novos(b.contas, dao.contas(), { it.id }, { it.deletedAt == null }, { it.nomeNorm }) {
                it.copy(updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null)
            },
        )
        dao.gravarCategorias(
            novos(b.categorias, dao.categorias(), { it.id }, { it.deletedAt == null }, { it.nomeNorm }) {
                it.copy(
                    grupoPadraoId = idOuNulo(it.grupoPadraoId),
                    updatedAt = agora,
                    deviceId = aparelho,
                    dirty = true,
                    serverRevision = null,
                )
            },
        )
        // A chave da subcategoria usa a categoria já reapontada (mescla da categoria-mãe primeiro).
        dao.gravarSubcategorias(
            novos(
                b.subcategorias,
                dao.subcategorias(),
                { it.id },
                { it.deletedAt == null },
                { id(it.categoriaId) to it.nomeNorm },
            ) {
                it.copy(categoriaId = id(it.categoriaId), updatedAt = agora, deviceId = aparelho, dirty = true, serverRevision = null)
            },
        )
    }
}
