package br.app.contacerta.domain.repo

import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.model.Subcategoria
import kotlinx.coroutines.flow.Flow

/** Já existe um cadastro ativo com o mesmo nome normalizado (FR-030a). */
class NomeDuplicadoException(
    val nome: String,
) : IllegalArgumentException("Já existe um cadastro chamado \"$nome\"")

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
}
