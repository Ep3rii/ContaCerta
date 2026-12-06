package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.calc.TransferenciaRule
import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.seed.ListaSugerida

/** Modos de importação (FR-023). */
enum class ModoImportacao {
    /** Mantém os lançamentos atuais e ignora duplicados (regra I3). */
    ACRESCENTAR,

    /** Exclui todos os lançamentos atuais e grava os da planilha. Não pode ser desfeita (FR-023a). */
    SUBSTITUIR,
}

/** Resumo mostrado antes de confirmar a importação (FR-023). */
data class ResumoImportacao(
    val abasLidas: List<String>,
    val abasIgnoradas: List<String>,
    val importados: Int,
    val duplicados: Int,
    val semData: Int,
    val semValor: Int,
    val invalidas: Int,
    val contasCriadas: List<String>,
    val categoriasCriadas: List<String>,
    val subcategoriasCriadas: List<String>,
    val gruposCriados: List<String>,
) {
    /** `true` se nenhuma aba tinha as colunas "Data" e "Descrição" (US4-8): nada é alterado. */
    val semAbasValidas: Boolean get() = abasLidas.isEmpty()
}

/** Cadastros e chaves de duplicidade já gravados no aparelho, usados para montar o plano. */
data class EstadoAtual(
    val contas: List<Conta>,
    val grupos: List<Grupo>,
    val categorias: List<Categoria>,
    val subcategorias: List<Subcategoria>,
    /** Chaves `dedupe_key` (regra I3) dos lançamentos ativos. */
    val chaves: Set<String>,
)

/**
 * Plano completo de uma importação (regra I4): tudo o que será gravado, montado em memória antes de
 * qualquer alteração. Só é aplicado depois que o usuário confirma o [resumo].
 */
data class PlanoImportacao(
    val importacaoId: Id,
    val nomeArquivo: String,
    val modo: ModoImportacao,
    val resumo: ResumoImportacao,
    val novasContas: List<Conta>,
    val novosGrupos: List<Grupo>,
    val novasCategorias: List<Categoria>,
    val novasSubcategorias: List<Subcategoria>,
    val lancamentos: List<Lancamento>,
)

/**
 * Acumula o resultado da leitura de um arquivo, aba por aba e linha por linha, sem guardar as células.
 * Depois, [montar] aplica as regras I2 (cadastros novos) e I3 (duplicados) sobre o [EstadoAtual].
 */
class LeituraPlanilha {
    private val abasLidas = mutableListOf<String>()
    private val abasIgnoradas = mutableListOf<String>()
    private val linhas = mutableListOf<LinhaImportada>()
    private var semData = 0
    private var semValor = 0
    private var invalidas = 0

    /** Quantidade de linhas válidas lidas até agora. */
    val validas: Int get() = linhas.size

    /** Registra uma aba sem as colunas obrigatórias (regra I1). */
    fun ignorarAba(nome: String) {
        abasIgnoradas += nome
    }

    /** Registra uma aba válida. As linhas seguintes pertencem a ela. */
    fun lerAba(nome: String) {
        abasLidas += nome
    }

    /** Registra o resultado de uma linha (regra I2). */
    fun registrar(resultado: ResultadoLinha) {
        when (resultado) {
            is ResultadoLinha.Valida -> linhas += resultado.linha
            ResultadoLinha.SemData -> semData++
            ResultadoLinha.SemValor -> semValor++
            ResultadoLinha.Invalida -> invalidas++
            ResultadoLinha.Vazia -> Unit
        }
    }

    /**
     * Monta o plano. No modo [ModoImportacao.ACRESCENTAR], linhas cuja chave I3 já existe no aparelho ou que
     * repetem uma linha anterior do mesmo arquivo são ignoradas e contadas como duplicadas. Cadastros são
     * reaproveitados pelo nome normalizado (regra U1); os que faltam são criados.
     */
    fun montar(
        nomeArquivo: String,
        modo: ModoImportacao,
        atual: EstadoAtual,
        importacaoId: Id,
        novoId: () -> Id,
    ): PlanoImportacao {
        val cadastros = ResolvedorCadastros(atual, novoId)
        val vistas = if (modo == ModoImportacao.ACRESCENTAR) atual.chaves.toHashSet() else HashSet()
        var duplicados = 0
        val lancamentos = ArrayList<Lancamento>(linhas.size)
        for (linha in linhas) {
            val chave =
                DedupeKey.gerar(
                    linha.data,
                    linha.conta,
                    linha.descricao,
                    linha.entrada,
                    linha.saida,
                    linha.transfEntrada,
                    linha.transfSaida,
                )
            if (modo == ModoImportacao.ACRESCENTAR && !vistas.add(chave)) {
                duplicados++
                continue
            }
            lancamentos += cadastros.lancamento(linha, importacaoId, novoId())
        }
        val resumo =
            ResumoImportacao(
                abasLidas = abasLidas.toList(),
                abasIgnoradas = abasIgnoradas.toList(),
                importados = lancamentos.size,
                duplicados = duplicados,
                semData = semData,
                semValor = semValor,
                invalidas = invalidas,
                contasCriadas = cadastros.contas.map { it.nome },
                categoriasCriadas = cadastros.categorias.map { it.nome },
                subcategoriasCriadas = cadastros.subcategorias.map { it.nome },
                gruposCriados = cadastros.grupos.map { it.nome },
            )
        return PlanoImportacao(
            importacaoId = importacaoId,
            nomeArquivo = nomeArquivo,
            modo = modo,
            resumo = resumo,
            novasContas = cadastros.contas,
            novosGrupos = cadastros.grupos,
            novasCategorias = cadastros.categorias,
            novasSubcategorias = cadastros.subcategorias,
            lancamentos = lancamentos,
        )
    }
}

/** Encontra cadastros existentes pelo nome normalizado ou cria os que faltam (regras I2 e U1). */
private class ResolvedorCadastros(
    atual: EstadoAtual,
    private val novoId: () -> Id,
) {
    private val contasPorNome = atual.contas.associateByTo(HashMap()) { it.nomeNorm }
    private val gruposPorNome = atual.grupos.associateByTo(HashMap()) { it.nomeNorm }
    private val categoriasPorNome = atual.categorias.associateByTo(HashMap()) { it.nomeNorm }
    private val categoriasPorId = atual.categorias.associateByTo(HashMap()) { it.id }
    private val subcategoriasPorChave = atual.subcategorias.associateByTo(HashMap()) { it.categoriaId to it.nomeNorm }
    private val ordemConta = atual.contas.size
    private val ordemGrupo = atual.grupos.size
    private val ordemCategoria = atual.categorias.size

    val contas = mutableListOf<Conta>()
    val grupos = mutableListOf<Grupo>()
    val categorias = mutableListOf<Categoria>()
    val subcategorias = mutableListOf<Subcategoria>()

    fun lancamento(
        linha: LinhaImportada,
        importacaoId: Id,
        id: Id,
    ): Lancamento {
        val categoria = categoria(linha.categoria)
        val base =
            Lancamento(
                id = id,
                data = linha.data,
                tipo = TipoLancamento.SAIDA,
                contaId = conta(linha.conta).id,
                contaVinculadaId = linha.contaVinculada.takeIf { it.isNotEmpty() }?.let { conta(it).id },
                descricao = linha.descricao,
                categoriaId = categoria.id,
                subcategoriaId = linha.subcategoria.takeIf { it.isNotEmpty() }?.let { subcategoria(categoria.id, it).id },
                grupoId = grupo(linha.grupo).id,
                entrada = linha.entrada,
                saida = linha.saida,
                transfEntrada = linha.transfEntrada,
                transfSaida = linha.transfSaida,
                origem = OrigemLancamento.IMPORTACAO,
                importacaoId = importacaoId,
            )
        return TransferenciaRule.materializar(base, categoriasPorId[categoria.id])
    }

    private fun conta(nome: String): Conta =
        contasPorNome.getOrPut(TextoNormalizado.normalizar(nome)) {
            val i = ordemConta + contas.size
            Conta(
                novoId(),
                nome.take(Conta.NOME_MAX),
                TipoConta.CORRENTE,
                cor = ListaSugerida.cor(i),
                icone = ListaSugerida.iconePara(TipoConta.CORRENTE),
                ordem = i,
            )
                .also { contas += it }
        }

    private fun grupo(nome: String): Grupo =
        gruposPorNome.getOrPut(TextoNormalizado.normalizar(nome)) {
            Grupo(novoId(), nome.take(Grupo.NOME_MAX), ListaSugerida.faixaDoGrupo(nome), ordem = ordemGrupo + grupos.size).also {
                grupos +=
                    it
            }
        }

    private fun categoria(nome: String): Categoria =
        categoriasPorNome.getOrPut(TextoNormalizado.normalizar(nome)) {
            val tipo = if (TextoNormalizado.normalizar(nome) in NOMES_TRANSFERENCIA) TipoCategoria.TRANSFERENCIA else TipoCategoria.AMBOS
            Categoria(novoId(), nome.take(Categoria.NOME_MAX), tipo, ordem = ordemCategoria + categorias.size)
                .also {
                    categorias += it
                    categoriasPorId[it.id] = it
                }
        }

    private fun subcategoria(
        categoriaId: Id,
        nome: String,
    ): Subcategoria =
        subcategoriasPorChave.getOrPut(categoriaId to TextoNormalizado.normalizar(nome)) {
            Subcategoria(novoId(), categoriaId, nome.take(Subcategoria.NOME_MAX)).also { subcategorias += it }
        }

    companion object {
        /** Categorias criadas com estes nomes são de transferência (regra I2). */
        private val NOMES_TRANSFERENCIA = setOf("transf entrada", "transf saida")
    }
}

/** Importação já gravada, como aparece na opção "Desfazer última importação" (FR-023a). */
data class ImportacaoRegistrada(
    val id: Id,
    val nomeArquivo: String,
    /** Instante da importação (epoch ms). */
    val iniciadaEm: Long,
    val modo: ModoImportacao,
    val importados: Int,
    val desfeita: Boolean,
) {
    /** Só a última importação no modo acrescentar, ainda não desfeita, pode ser desfeita. */
    val podeDesfazer: Boolean get() = modo == ModoImportacao.ACRESCENTAR && !desfeita
}
