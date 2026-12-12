package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.LancamentoRepository
import kotlinx.datetime.LocalDate

/**
 * Monta o formulário a partir de um lançamento existente, para editar ou duplicar (US1-6: duplicar usa a
 * data de hoje). Retorna `null` se não existir ou se tiver mais de um valor preenchido (`MISTO`, ou
 * transferência importada com duas colunas), que o formulário não consegue representar sem perder valores.
 */
class CarregarFormulario(
    private val repo: LancamentoRepository,
) {
    /**
     * Formulário do lançamento [id]; com [duplicarCom], a data é trocada por ela (duplicação). Retorna `null`
     * se o lançamento não existir ou não puder ser representado no formulário.
     */
    suspend operator fun invoke(
        id: Id,
        duplicarCom: LocalDate? = null,
    ): FormularioLancamento? {
        val l = repo.obter(id)?.takeIf { it.tipo != TipoLancamento.MISTO } ?: return null
        val data = duplicarCom ?: l.data
        val form = if (l.transferenciaId != null) deTransferenciaEmPar(l, l.transferenciaId, data) else deLinhaUnica(l, data)
        // A cópia de um lançamento que repete não começa outra repetição. Um mês de uma série (spec 021) mostra a
        // repetição ligada; salvar pergunta se a mudança vale só para ele.
        val emSerie = duplicarCom == null && l.serieId != null
        val repete = duplicarCom == null && (l.repetirDia != null || emSerie)
        val meses = l.repetirAte?.takeIf { repete }?.let { PrazoRepeticao.mesesRestantes(l.data, it).toString() }.orEmpty()
        val copia = form?.copy(repetir = repete, repetirMesesTexto = meses, emSerie = emSerie)
        // A cópia de uma parcela é um gasto à vista; editar mostra qual parcela é.
        return when {
            l.parcelamentoId == null -> copia
            duplicarCom != null -> copia?.copy(modalidade = Modalidade.NA_HORA)
            else -> copia?.copy(parcela = l.parcela, parcelas = l.parcelas)
        }
    }

    private suspend fun deTransferenciaEmPar(
        l: Lancamento,
        transferenciaId: Id,
        data: LocalDate,
    ): FormularioLancamento {
        val par = repo.obterTransferencia(transferenciaId)
        val saida = par.firstOrNull { it.transfSaida.isPositive } ?: l
        val entrada = par.firstOrNull { it.id != saida.id }
        return FormularioLancamento(
            tipo = TipoLancamento.TRANSFERENCIA,
            data = data,
            contaId = saida.contaId,
            contaDestinoId = entrada?.contaId ?: saida.contaVinculadaId,
            descricao = saida.descricao,
            categoriaId = saida.categoriaId,
            grupoId = saida.grupoId,
            valorTexto = MoedaBr.formatarSemSimbolo(saida.transfSaida),
            observacao = saida.observacao.orEmpty(),
            forma = saida.forma,
            modalidade = saida.modalidade,
        )
    }

    /** Lançamento simples ou transferência de linha única; `null` se tiver mais de um valor preenchido. */
    private fun deLinhaUnica(
        l: Lancamento,
        data: LocalDate,
    ): FormularioLancamento? {
        val positivos = listOf(l.entrada, l.saida, l.transfEntrada, l.transfSaida).filter { it.isPositive }
        if (positivos.size > 1) return null
        val valor = positivos.firstOrNull() ?: Money.ZERO
        val tipo = if (l.ehTransferencia) TipoLancamento.TRANSFERENCIA else l.tipo
        val recebe = l.ehTransferencia && (l.transfEntrada + l.entrada).isPositive
        return FormularioLancamento(
            tipo = tipo,
            data = data,
            contaId = if (recebe) l.contaVinculadaId else l.contaId,
            contaDestinoId = if (recebe) l.contaId else l.contaVinculadaId,
            descricao = l.descricao,
            categoriaId = l.categoriaId,
            subcategoriaId = l.subcategoriaId,
            grupoId = l.grupoId,
            valorTexto = MoedaBr.formatarSemSimbolo(valor),
            observacao = l.observacao.orEmpty(),
            forma = l.forma,
            modalidade = l.modalidade,
        )
    }
}
