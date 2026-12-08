package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento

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
