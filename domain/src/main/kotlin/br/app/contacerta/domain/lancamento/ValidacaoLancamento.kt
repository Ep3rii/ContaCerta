package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate

/** Campos do formulário de lançamento (FR-001). */
enum class CampoLancamento { DATA, CONTA, CONTA_DESTINO, DESCRICAO, CATEGORIA, SUBCATEGORIA, GRUPO, VALOR, OBSERVACAO }

/** Erros mostrados no próprio campo (FR-002). */
enum class ErroCampo {
    OBRIGATORIO,
    TEXTO_LONGO,
    VALOR_ZERO,
    VALOR_INVALIDO,
    VALOR_ACIMA_LIMITE,
    CONTA_ARQUIVADA,
    MESMA_CONTA,
    SUBCATEGORIA_INVALIDA,
    CATEGORIA_INCOMPATIVEL,
    REPETICAO_ANTIGA,
}

/**
 * Dados digitados no formulário. [tipo] é `ENTRADA`, `SAIDA` ou `TRANSFERENCIA`; numa transferência,
 * [contaId] é a origem e [contaDestinoId] o destino. O valor fica como texto até ser validado.
 */
data class FormularioLancamento(
    val tipo: TipoLancamento = TipoLancamento.SAIDA,
    val data: LocalDate? = null,
    val contaId: Id? = null,
    val contaDestinoId: Id? = null,
    val descricao: String = "",
    val categoriaId: Id? = null,
    val subcategoriaId: Id? = null,
    val grupoId: Id? = null,
    val valorTexto: String = "",
    val observacao: String = "",
    val repetir: Boolean = false,
)

/** Categorias que podem aparecer no formulário para cada tipo de lançamento (FR-014a). */
object CategoriasCompativeis {
    /**
     * `true` se uma categoria do tipo [tipoCategoria] serve para um lançamento [tipo]: saída aceita DESPESA ou AMBOS,
     * entrada aceita RECEITA ou AMBOS, transferência só TRANSFERENCIA, e MISTO (importado) aceita qualquer uma.
     */
    fun compativel(
        tipo: TipoLancamento,
        tipoCategoria: TipoCategoria,
    ): Boolean =
        when (tipo) {
            TipoLancamento.SAIDA -> tipoCategoria == TipoCategoria.DESPESA || tipoCategoria == TipoCategoria.AMBOS
            TipoLancamento.ENTRADA -> tipoCategoria == TipoCategoria.RECEITA || tipoCategoria == TipoCategoria.AMBOS
            TipoLancamento.TRANSFERENCIA -> tipoCategoria == TipoCategoria.TRANSFERENCIA
            TipoLancamento.MISTO -> true
        }

    /** Categorias ativas e compatíveis com [tipo], na ordem recebida. */
    fun filtrar(
        tipo: TipoLancamento,
        categorias: List<Categoria>,
    ): List<Categoria> = categorias.filter { !it.arquivada && compativel(tipo, it.tipo) }
}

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
        if (form.observacao.trim().length > Lancamento.OBSERVACAO_MAX) {
            erros[CampoLancamento.OBSERVACAO] = ErroCampo.TEXTO_LONGO
        }
        return erros
    }

    /** Valor interpretado (sempre positivo) ou `null` se inválido. */
    fun valor(texto: String): Money? = MoedaBr.interpretar(texto)?.takeIf { validarValor(texto) == null }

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
