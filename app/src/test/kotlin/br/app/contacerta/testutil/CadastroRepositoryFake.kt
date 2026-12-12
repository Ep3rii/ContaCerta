package br.app.contacerta.testutil

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.repo.CadastroRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class CadastroRepositoryFake : CadastroRepository {
    val contas = MutableStateFlow(listOf(Dados.nubank, Dados.inter))
    val grupos = MutableStateFlow(listOf(Dados.necessidades, Dados.desejos, Dados.transferencia))
    val categorias =
        MutableStateFlow(listOf(Dados.alimentacao, Dados.lazer, Dados.receitas, Dados.transfSaida, Dados.transfEntrada))
    val subcategorias = MutableStateFlow(listOf(Dados.mercado))

    /** Lançamentos por cadastro, para simular "em uso" (FR-016). */
    val usos = mutableMapOf<Pair<br.app.contacerta.domain.repo.TipoCadastro, Id>, Int>()
    val exclusoes = mutableListOf<Triple<br.app.contacerta.domain.repo.TipoCadastro, Id, Id?>>()

    override fun observarContas(): Flow<List<Conta>> = contas

    override fun observarGrupos(): Flow<List<Grupo>> = grupos

    override fun observarCategorias(): Flow<List<Categoria>> = categorias

    override fun observarSubcategorias(): Flow<List<Subcategoria>> = subcategorias

    /** Bancos pedidos na última carga da lista sugerida (spec 016); nulo se ela não foi carregada. */
    var bancosDaLista: Set<String>? = null

    override suspend fun carregarListaSugerida(bancos: Set<String>?) {
        bancosDaLista = bancos ?: emptySet()
    }

    private fun <T> duplicado(
        lista: List<T>,
        id: Id,
        nomeNorm: String,
        idDe: (T) -> Id,
        normDe: (T) -> String,
    ) {
        lista.firstOrNull {
            idDe(it) != id && normDe(it) == nomeNorm
        }?.let { throw br.app.contacerta.domain.repo.NomeDuplicadoException(nomeNorm) }
    }

    override suspend fun salvarConta(conta: Conta) {
        duplicado(contas.value, conta.id, conta.nomeNorm, { it.id }, { it.nomeNorm })
        contas.value =
            contas.value.map { if (it.id == conta.id) conta else it }.let { l -> if (l.any { it.id == conta.id }) l else l + conta }
    }

    override suspend fun salvarGrupo(grupo: Grupo) {
        duplicado(grupos.value, grupo.id, grupo.nomeNorm, { it.id }, { it.nomeNorm })
        grupos.value =
            grupos.value.map { if (it.id == grupo.id) grupo else it }.let { l -> if (l.any { it.id == grupo.id }) l else l + grupo }
    }

    override suspend fun salvarCategoria(categoria: Categoria) {
        duplicado(categorias.value, categoria.id, categoria.nomeNorm, { it.id }, { it.nomeNorm })
        categorias.value =
            categorias.value.map {
                if (it.id ==
                    categoria.id
                ) {
                    categoria
                } else {
                    it
                }
            }.let { l -> if (l.any { it.id == categoria.id }) l else l + categoria }
    }

    override suspend fun salvarSubcategoria(subcategoria: Subcategoria) {
        subcategorias.value =
            subcategorias.value.map {
                if (it.id ==
                    subcategoria.id
                ) {
                    subcategoria
                } else {
                    it
                }
            }.let { l -> if (l.any { it.id == subcategoria.id }) l else l + subcategoria }
    }

    override suspend fun contarUsos(
        tipo: br.app.contacerta.domain.repo.TipoCadastro,
        id: Id,
    ): Int = usos[tipo to id] ?: 0

    override suspend fun excluir(
        tipo: br.app.contacerta.domain.repo.TipoCadastro,
        id: Id,
        destinoId: Id?,
    ) {
        val emUso = contarUsos(tipo, id)
        if (emUso > 0 && destinoId == null && tipo != br.app.contacerta.domain.repo.TipoCadastro.SUBCATEGORIA) {
            throw br.app.contacerta.domain.repo.CadastroEmUsoException(emUso)
        }
        exclusoes += Triple(tipo, id, destinoId)
        when (tipo) {
            br.app.contacerta.domain.repo.TipoCadastro.CONTA -> contas.value = contas.value.filter { it.id != id }
            br.app.contacerta.domain.repo.TipoCadastro.CATEGORIA -> categorias.value = categorias.value.filter { it.id != id }
            br.app.contacerta.domain.repo.TipoCadastro.SUBCATEGORIA -> subcategorias.value = subcategorias.value.filter { it.id != id }
            br.app.contacerta.domain.repo.TipoCadastro.GRUPO -> grupos.value = grupos.value.filter { it.id != id }
        }
    }

    override suspend fun reordenarContas(ids: List<Id>) {
        contas.value = ids.mapIndexedNotNull { i, id -> contas.value.firstOrNull { it.id == id }?.copy(ordem = i) }
    }
}
