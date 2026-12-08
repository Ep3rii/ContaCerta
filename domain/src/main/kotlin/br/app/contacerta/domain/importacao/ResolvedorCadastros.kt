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

/** Encontra cadastros existentes pelo nome normalizado ou cria os que faltam (regras I2 e U1). */
internal class ResolvedorCadastros(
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
