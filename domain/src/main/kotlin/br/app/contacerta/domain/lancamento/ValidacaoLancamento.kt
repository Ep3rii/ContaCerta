package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoLancamento

/** Validação do formulário (FR-002, FR-014a), com as restrições de data-model.md › Lançamento. */
object ValidacaoLancamento {
    /** Retorna os erros por campo; vazio quando o formulário é válido. */
    fun validar(
        form: FormularioLancamento,
        contas: List<Conta>,
        categorias: List<Categoria>,
        subcategorias: List<Subcategoria>,
    ): Map<CampoLancamento, ErroCampo> {
        val erros = linkedMapOf<CampoLancamento, ErroCampo>()
        if (form.data == null) erros[CampoLancamento.DATA] = ErroCampo.OBRIGATORIO
        validarDescricao(form.descricao)?.let { erros[CampoLancamento.DESCRICAO] = it }
        validarValor(form.valorTexto)?.let { erros[CampoLancamento.VALOR] = it }
        validarConta(form.contaId, contas)?.let { erros[CampoLancamento.CONTA] = it }
        if (form.tipo == TipoLancamento.TRANSFERENCIA) {
            validarDestino(form, contas)?.let { erros[CampoLancamento.CONTA_DESTINO] = it }
        }
        validarCategoria(form, categorias)?.let { erros[CampoLancamento.CATEGORIA] = it }
        validarSubcategoria(form, subcategorias)?.let { erros[CampoLancamento.SUBCATEGORIA] = it }
        if (form.grupoId == null) erros[CampoLancamento.GRUPO] = ErroCampo.OBRIGATORIO
        erros += errosDeQuantidade(form)
        if (form.observacao.trim().length > Lancamento.OBSERVACAO_MAX) {
            erros[CampoLancamento.OBSERVACAO] = ErroCampo.TEXTO_LONGO
        }
        return erros
    }

    /** Valor interpretado (sempre positivo) ou `null` se inválido. */
    fun valor(texto: String): Money? = MoedaBr.interpretar(texto)?.takeIf { validarValor(texto) == null }

    /** Parcelas de uma compra nova e prazo de uma repetição: números dentro do intervalo aceito. */
    private fun errosDeQuantidade(form: FormularioLancamento): Map<CampoLancamento, ErroCampo> =
        buildMap {
            if (form.criaParcelas && Parcelamento.quantidade(form.parcelasTexto) == null) {
                put(CampoLancamento.PARCELAS, ErroCampo.PARCELAS_INVALIDAS)
            }
            if (form.repetir && PrazoRepeticao.ler(form.repetirMesesTexto) == PrazoRepeticao.Leitura.Invalido) {
                put(CampoLancamento.REPETIR_MESES, ErroCampo.PRAZO_INVALIDO)
            }
        }

    private fun validarDestino(
        form: FormularioLancamento,
        contas: List<Conta>,
    ): ErroCampo? =
        when (form.contaDestinoId) {
            null -> ErroCampo.OBRIGATORIO
            form.contaId -> ErroCampo.MESMA_CONTA
            else -> validarConta(form.contaDestinoId, contas)
        }

    private fun validarCategoria(
        form: FormularioLancamento,
        categorias: List<Categoria>,
    ): ErroCampo? {
        val categoria = categorias.firstOrNull { it.id == form.categoriaId } ?: return ErroCampo.OBRIGATORIO
        val compativel = CategoriasCompativeis.compativel(form.tipo, categoria.tipo)
        return if (compativel) null else ErroCampo.CATEGORIA_INCOMPATIVEL
    }

    private fun validarSubcategoria(
        form: FormularioLancamento,
        subcategorias: List<Subcategoria>,
    ): ErroCampo? {
        val subId = form.subcategoriaId ?: return null
        val pertence = subcategorias.any { it.id == subId && it.categoriaId == form.categoriaId }
        return if (pertence) null else ErroCampo.SUBCATEGORIA_INVALIDA
    }

    private fun validarDescricao(descricao: String): ErroCampo? {
        val d = descricao.trim()
        return when {
            d.isEmpty() -> ErroCampo.OBRIGATORIO
            d.length > Lancamento.DESCRICAO_MAX -> ErroCampo.TEXTO_LONGO
            else -> null
        }
    }

    private fun validarValor(texto: String): ErroCampo? {
        if (texto.isBlank()) return ErroCampo.OBRIGATORIO
        val v = MoedaBr.interpretar(texto) ?: return ErroCampo.VALOR_INVALIDO
        return when {
            !v.isPositive -> ErroCampo.VALOR_ZERO
            v.cents > Money.MAX_LANCAMENTO_CENTS -> ErroCampo.VALOR_ACIMA_LIMITE
            else -> null
        }
    }

    private fun validarConta(
        id: Id?,
        contas: List<Conta>,
    ): ErroCampo? {
        val conta = contas.firstOrNull { it.id == id } ?: return ErroCampo.OBRIGATORIO
        return if (conta.arquivada) ErroCampo.CONTA_ARQUIVADA else null
    }
}
