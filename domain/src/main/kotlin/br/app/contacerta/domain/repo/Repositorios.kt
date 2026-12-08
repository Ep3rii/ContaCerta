package br.app.contacerta.domain.repo

import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Já existe um cadastro ativo com o mesmo nome normalizado (FR-030a). */
class NomeDuplicadoException(
    val nome: String,
) : IllegalArgumentException("Já existe um cadastro chamado \"$nome\"")

/** Tipos de cadastro que lançamentos usam (FR-013 a FR-016). */
enum class TipoCadastro { CONTA, CATEGORIA, SUBCATEGORIA, GRUPO }

/**
 * O cadastro tem [quantidade] lançamentos e não pode ser excluído sem um destino para eles (FR-016).
 * Alternativa: arquivar, que preserva o histórico.
 */
class CadastroEmUsoException(
    val quantidade: Int,
) : IllegalStateException("Cadastro usado por $quantidade lançamento(s): escolha um destino ou arquive")

/** Falha ao gravar no armazenamento local (ex.: armazenamento cheio). */
class FalhaDeGravacaoException(
    cause: Throwable,
) : RuntimeException("Não foi possível salvar no aparelho", cause)

/** Acesso aos lançamentos. Toda gravação marca o registro como pendente de sincronização. */
interface LancamentoRepository {
    /** Lançamentos ativos (não excluídos), mais recentes primeiro. */
    fun observarTodos(): Flow<List<Lancamento>>

    /** Lançamento com o [id] informado, ou `null` se não existir. */
    suspend fun obter(id: Id): Lancamento?

    /** Grava (cria ou atualiza) um lançamento simples de entrada ou saída. */
    suspend fun salvar(lancamento: Lancamento)

    /**
     * Grava os dois lados de uma transferência em uma única transação (FR-001a).
     * Os dois devem ter o mesmo `transferenciaId`.
     */
    suspend fun salvarTransferencia(
        saida: Lancamento,
        entrada: Lancamento,
    )

    /**
     * Em uma única transação, exclui logicamente [excluirIds] e grava [novos]. Usado quando a edição troca
     * o tipo (simples ↔ transferência): se a gravação falhar, nada muda (edge case "armazenamento cheio").
     */
    suspend fun substituir(
        excluirIds: List<Id>,
        novos: List<Lancamento>,
    )

    /** Os dois lados da transferência [transferenciaId], se existirem. */
    suspend fun obterTransferencia(transferenciaId: Id): List<Lancamento>

    /** Lançamentos ativos que repetem todo mês (os dois lados, numa transferência). */
    suspend fun obterRepetindo(): List<Lancamento>

    /**
     * Em uma única transação, tira a marca de repetição de [origens] e grava [copias]. Se uma origem já não repete
     * ou uma cópia já existiu (mesmo excluída), não grava as cópias e retorna `false`.
     */
    suspend fun avancarRepeticao(
        origens: List<Id>,
        copias: List<Lancamento>,
    ): Boolean

    /** Exclusão lógica; numa transferência, exclui os dois lados. Retorna os registros excluídos. */
    suspend fun excluir(id: Id): List<Lancamento>

    /**
     * Desfaz uma exclusão (FR-003). Se o registro ainda não foi enviado à nuvem, é reativado; se já foi,
     * é recriado com novo id (contracts/sync-protocol.md).
     */
    suspend fun desfazerExclusao(excluidos: List<Lancamento>)
}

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

    /** Grava a lista sugerida (FR-017). Cadastros com nome já existente são mantidos. */
    suspend fun carregarListaSugerida()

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

/** Metas 50/30/20 (sincronizáveis). */
interface ConfigRepository {
    /** Configuração atual do usuário (metas 50/30/20); emite de novo a cada alteração. */
    fun observar(): Flow<ConfigUsuario>

    /** Grava a configuração do usuário (sincronizada com a nuvem). */
    suspend fun salvar(config: ConfigUsuario)
}

/** Preferências deste aparelho (nunca sincronizadas). */
interface PreferenciasRepository {
    /** Preferências atuais deste aparelho; emite de novo a cada alteração. */
    val preferencias: Flow<Preferencias>

    /** Aplica [transformacao] às preferências atuais e grava o resultado de forma atômica. */
    suspend fun atualizar(transformacao: (Preferencias) -> Preferencias)
}

/**
 * Indicadores agregados no banco (research R11): mesmas regras de `ResumoPeriodo`, `GraficoMensal` e
 * `RankingCategorias`, calculadas em SQL sobre `eh_transferencia` materializado.
 */
interface ResumoRepository {
    /** Receitas, despesas, resultado e total transferido do [periodo] (valores em centavos); transferências não entram no resultado. */
    fun observarResumo(periodo: Periodo): Flow<Resumo>

    /** Gráfico do ano do período (ou do ano mais recente com dados); `null` sem lançamentos. */
    fun observarGraficoMensal(periodo: Periodo): Flow<GraficoAno?>

    /** Total de despesas (centavos) por categoria no [periodo], sem contar transferências. */
    fun observarDespesasPorCategoria(periodo: Periodo): Flow<List<TotalCategoria>>

    /** Anos com lançamentos, do mais recente para o mais antigo. */
    fun observarAnosComDados(): Flow<List<Int>>

    /** Despesas (saídas não-transferência) por grupo no [periodo] — base da regra 50/30/20 (M1). */
    fun observarDespesasPorGrupo(periodo: Periodo): Flow<Map<Id, Money>>

    /** Despesas da [categoriaId] no [periodo] por subcategoria; chave nula = sem subcategoria (FR-021). */
    fun observarDespesasPorSubcategoria(
        periodo: Periodo,
        categoriaId: Id,
    ): Flow<Map<Id?, Money>>
}

/** Movimento e saldo por conta (US5, FR-018), calculados no banco com as regras C1 e S1. */
interface ResumoContasRepository {
    /** Movimento de cada conta no [periodo]; contas sem movimento não aparecem. */
    fun observarResumoPorConta(periodo: Periodo): Flow<Map<Id, ResumoConta>>

    /** Saldo atual de cada conta até [hoje], inclusive (datas futuras ficam de fora). */
    fun observarSaldos(hoje: LocalDate): Flow<Map<Id, Money>>
}
