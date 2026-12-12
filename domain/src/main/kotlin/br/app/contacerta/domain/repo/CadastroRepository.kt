package br.app.contacerta.domain.repo

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.coroutines.flow.Flow

/** Acesso a contas, grupos, categorias e subcategorias. Nomes são únicos pela chave normalizada. */
interface CadastroRepository {
    /** Contas ativas (não excluídas), na ordem de exibição. */
    fun observarContas(): Flow<List<Conta>>

    /** Grupos ativos (ex.: Necessidades, Desejos), na ordem de exibição. */
    fun observarGrupos(): Flow<List<Grupo>>

    /** Categorias ativas, na ordem de exibição. */
    fun observarCategorias(): Flow<List<Categoria>>

    /** Subcategorias ativas, em ordem alfabética. */
    fun observarSubcategorias(): Flow<List<Subcategoria>>

    /**
     * Grava a lista sugerida (FR-017), só com os [bancos] escolhidos (spec 016; nulo grava todos). Cadastros com nome já
     * existente são mantidos.
     */
    suspend fun carregarListaSugerida(bancos: Set<String>? = null)

    /** @throws NomeDuplicadoException se outro cadastro ativo tiver o mesmo nome normalizado. */
    suspend fun salvarConta(conta: Conta)

    /** Grava (cria ou atualiza) um grupo. @throws NomeDuplicadoException se o nome normalizado já existir (FR-030a). */
    suspend fun salvarGrupo(grupo: Grupo)

    /** Grava (cria ou atualiza) uma categoria. @throws NomeDuplicadoException se o nome normalizado já existir (FR-030a). */
    suspend fun salvarCategoria(categoria: Categoria)

    /** Grava (cria ou atualiza) uma subcategoria. @throws NomeDuplicadoException se o nome normalizado já existir (FR-030a). */
    suspend fun salvarSubcategoria(subcategoria: Subcategoria)

    /** Quantos lançamentos ativos usam o cadastro (numa conta, também como conta vinculada). */
    suspend fun contarUsos(
        tipo: TipoCadastro,
        id: Id,
    ): Int

    /**
     * Exclui o cadastro (FR-016). Se houver lançamentos, eles passam para [destinoId] antes da exclusão:
     * conta, categoria e grupo exigem destino; numa subcategoria, `null` deixa os lançamentos sem subcategoria.
     * Excluir uma categoria exclui também as subcategorias dela; excluir um grupo troca o grupo padrão das
     * categorias que o usavam pelo destino.
     * @throws CadastroEmUsoException se houver lançamentos e faltar o destino obrigatório.
     */
    suspend fun excluir(
        tipo: TipoCadastro,
        id: Id,
        destinoId: Id?,
    )

    /** Grava a ordem manual das contas: a primeira de [ids] fica em primeiro. */
    suspend fun reordenarContas(ids: List<Id>)
}
