package br.app.contacerta.testutil

import androidx.paging.PagingData
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.GraficoMensal
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.ResumoPeriodo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.domain.repo.ResumoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

object Dados {
    val nubank = Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val inter = Conta("inter", "Inter", TipoConta.CORRENTE, cor = 0, icone = "banco")
    val necessidades = Grupo("g-nec", "Necessidades", FaixaRegra.NECESSIDADES)
    val desejos = Grupo("g-des", "Desejos", FaixaRegra.DESEJOS)
    val transferencia = Grupo("g-tr", "Transferência", FaixaRegra.NENHUMA)
    val alimentacao = Categoria("c-ali", "Alimentação", TipoCategoria.DESPESA, grupoPadraoId = necessidades.id)
    val lazer = Categoria("c-laz", "Lazer e Bem-estar", TipoCategoria.DESPESA, grupoPadraoId = desejos.id)
    val receitas = Categoria("c-rec", "Receitas", TipoCategoria.RECEITA)
    val transfSaida = Categoria("c-ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)
    val transfEntrada =
        Categoria("c-te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA, grupoPadraoId = transferencia.id)
    val mercado = Subcategoria("s-mer", alimentacao.id, "Mercado")
}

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

    override suspend fun carregarListaSugerida() = Unit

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

class LancamentoRepositoryFake : LancamentoRepository {
    val ativos = MutableStateFlow<Map<Id, Lancamento>>(emptyMap())
    var falhar = false

    override fun observarTodos(): Flow<List<Lancamento>> = ativos.map { it.values.sortedByDescending { l -> l.data } }

    override suspend fun obter(id: Id) = ativos.value[id]

    override suspend fun salvar(lancamento: Lancamento) {
        if (falhar) throw FalhaDeGravacaoException(IllegalStateException("cheio"))
        ativos.value = ativos.value + (lancamento.id to lancamento)
    }

    override suspend fun salvarTransferencia(
        saida: Lancamento,
        entrada: Lancamento,
    ) {
        if (falhar) throw FalhaDeGravacaoException(IllegalStateException("cheio"))
        ativos.value = ativos.value + (saida.id to saida) + (entrada.id to entrada)
    }

    override suspend fun substituir(
        excluirIds: List<Id>,
        novos: List<Lancamento>,
    ) {
        if (falhar) throw FalhaDeGravacaoException(IllegalStateException("cheio"))
        ativos.value = ativos.value - excluirIds.toSet() + novos.associateBy { it.id }
    }

    override suspend fun obterTransferencia(transferenciaId: Id) = ativos.value.values.filter { it.transferenciaId == transferenciaId }

    override suspend fun excluir(id: Id): List<Lancamento> {
        val l = ativos.value[id] ?: return emptyList()
        val alvo = l.transferenciaId?.let { obterTransferencia(it) } ?: listOf(l)
        ativos.value = ativos.value - alvo.map { it.id }.toSet()
        return alvo
    }

    override suspend fun desfazerExclusao(excluidos: List<Lancamento>) {
        ativos.value = ativos.value + excluidos.associateBy { it.id }
    }

    override suspend fun obterRepetindo() = ativos.value.values.filter { it.repetirDia != null }

    override suspend fun avancarRepeticao(
        origens: List<Id>,
        copias: List<Lancamento>,
    ): Boolean {
        val repetiam = origens.all { ativos.value[it]?.repetirDia != null }
        val novas = copias.none { it.id in ativos.value }
        ativos.value += origens.mapNotNull { ativos.value[it] }.associate { it.id to it.copy(repetirDia = null) }
        if (repetiam && novas) ativos.value += copias.associateBy { it.id }
        return repetiam && novas
    }
}

class PreferenciasRepositoryFake : PreferenciasRepository {
    val estado = MutableStateFlow(Preferencias(primeiraAberturaConcluida = true))
    override val preferencias: Flow<Preferencias> = estado

    override suspend fun atualizar(transformacao: (Preferencias) -> Preferencias) {
        estado.value = transformacao(estado.value)
    }
}

/** Resumos calculados pelo domínio sobre o repositório falso (mesmas regras do SQL — research R11). */
class ResumoRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
    private val cadastros: CadastroRepositoryFake,
    private val falhar: Boolean = false,
) : ResumoRepository {
    override fun observarResumo(periodo: Periodo): Flow<Resumo> =
        lancamentos.observarTodos().map {
            if (falhar) throw android.database.sqlite.SQLiteException("falha simulada")
            ResumoPeriodo.calcular(it, periodo)
        }

    override fun observarGraficoMensal(periodo: Periodo): Flow<GraficoAno?> =
        lancamentos.observarTodos().map { GraficoMensal.calcular(it, periodo) }

    override fun observarDespesasPorCategoria(periodo: Periodo): Flow<List<TotalCategoria>> =
        combine(lancamentos.observarTodos(), cadastros.categorias) { l, c -> RankingCategorias.despesasPorCategoria(l, periodo, c) }

    override fun observarAnosComDados(): Flow<List<Int>> =
        lancamentos.observarTodos().map { l -> l.map { it.data.year }.distinct().sortedDescending() }

    override fun observarDespesasPorGrupo(periodo: Periodo): Flow<Map<Id, br.app.contacerta.domain.model.Money>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.Regra503020.despesasPorGrupo(it, periodo) }

    override fun observarDespesasPorSubcategoria(
        periodo: Periodo,
        categoriaId: Id,
    ): Flow<Map<Id?, br.app.contacerta.domain.model.Money>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.DetalheCategoria.despesasPorSubcategoria(it, periodo, categoriaId) }
}

/** Metas da regra 50/30/20 em memória. */
class ConfigRepositoryFake : br.app.contacerta.domain.repo.ConfigRepository {
    val config = MutableStateFlow(br.app.contacerta.domain.model.ConfigUsuario())

    override fun observar(): Flow<br.app.contacerta.domain.model.ConfigUsuario> = config

    override suspend fun salvar(config: br.app.contacerta.domain.model.ConfigUsuario) {
        require(config.valida)
        this.config.value = config
    }
}

/** Consulta da US3 em memória, com as regras de [FiltroLancamentos] (o SQL real é comparado a elas no :data). */
class ConsultaLancamentosRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
) : ConsultaLancamentosRepository {
    var falhar = false

    private fun todos(): Flow<List<Lancamento>> =
        lancamentos.observarTodos().map {
            check(!falhar) { "falha simulada" }
            it
        }

    override fun paginar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): Flow<PagingData<Lancamento>> = todos().map { PagingData.from(FiltroLancamentos.aplicar(it, filtro, periodo, ordenacao)) }

    override fun observarTotais(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): Flow<TotaisFiltro> = todos().map { FiltroLancamentos.totais(FiltroLancamentos.aplicar(it, filtro, periodo, Ordenacao.PADRAO)) }

    override fun observarRecentes(
        ate: kotlinx.datetime.LocalDate,
        limite: Int,
    ): Flow<List<Lancamento>> =
        todos().map { FiltroLancamentos.aplicar(it, FiltroLancamentos(dataFinal = ate), Periodo.TODOS, Ordenacao.PADRAO).take(limite) }

    override suspend fun listar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): List<Lancamento> = FiltroLancamentos.aplicar(lancamentos.observarTodos().first(), filtro, periodo, ordenacao)
}

/** Arquivos do aparelho em pastas temporárias. */
class ArquivosFake(
    private val pasta: java.io.File = kotlin.io.path.createTempDirectory("arquivos").toFile(),
) : br.app.contacerta.arquivos.ArquivosDoAparelho {
    /** Conteúdo do arquivo "escolhido" no seletor, por uri. */
    val documentos = mutableMapOf<String, Pair<String, ByteArray>>()

    /** Documentos criados pelo "Salvar em arquivo", por uri. */
    val salvos = mutableMapOf<String, java.io.ByteArrayOutputStream>()
    var descartados = 0

    override suspend fun copiarParaCache(uri: String): br.app.contacerta.arquivos.ArquivoEscolhido {
        val (nome, bytes) = documentos[uri] ?: throw java.io.FileNotFoundException(uri)
        val f = java.io.File.createTempFile("imp", ".tmp", pasta).apply { writeBytes(bytes) }
        return br.app.contacerta.arquivos.ArquivoEscolhido(f, nome)
    }

    override suspend fun abrirSaida(uri: String): java.io.OutputStream = java.io.ByteArrayOutputStream().also { salvos[uri] = it }

    override fun novoArquivoParaCompartilhar(nome: String): java.io.File = java.io.File(pasta, nome)

    override fun uriParaCompartilhar(arquivo: java.io.File): String = "content://teste/${arquivo.name}"

    override fun descartar(arquivo: br.app.contacerta.arquivos.ArquivoEscolhido) {
        descartados++
        arquivo.arquivo.delete()
    }
}

private const val SEPARADOR_LINHAS = "|"

/** Exportação que grava uma linha por lançamento da consulta, para conferir filtro, período e ordenação usados. */
class ExportacaoRepositoryFake(
    private val consulta: ConsultaLancamentosRepository,
) : br.app.contacerta.data.repo.ExportacaoRepository {
    var falhar = false
    val chamadas = mutableListOf<Triple<br.app.contacerta.data.repo.FormatoExportacao, FiltroLancamentos, Periodo>>()

    override suspend fun exportar(
        formato: br.app.contacerta.data.repo.FormatoExportacao,
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
        saida: java.io.OutputStream,
    ): Int {
        if (falhar) throw java.io.IOException("disco cheio")
        chamadas += Triple(formato, filtro, periodo)
        val lista = consulta.listar(filtro, periodo, ordenacao)
        saida.write(lista.joinToString(SEPARADOR_LINHAS) { it.descricao }.toByteArray())
        return lista.size
    }
}

/** Movimento e saldo por conta calculados pelas regras do domínio sobre o [LancamentoRepositoryFake]. */
class ResumoContasRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
    private val cadastros: CadastroRepositoryFake,
) : br.app.contacerta.domain.repo.ResumoContasRepository {
    override fun observarResumoPorConta(periodo: Periodo): Flow<Map<Id, br.app.contacerta.domain.calc.ResumoConta>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.ResumoPorConta.calcular(it, periodo) }

    override fun observarSaldos(hoje: kotlinx.datetime.LocalDate): Flow<Map<Id, br.app.contacerta.domain.model.Money>> =
        combine(lancamentos.observarTodos(), cadastros.contas) { ls, contas ->
            contas.associate { it.id to br.app.contacerta.domain.calc.SaldoConta.calcular(it, ls, hoje) }
        }
}
