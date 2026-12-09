package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * Paga a fatura (spec 006, US3), no todo ou em parte: uma transferência da conta escolhida para o cartão. Assim a
 * despesa conta uma vez só, na compra, e o pagamento só tira o dinheiro da conta.
 */
class PagarFatura(
    private val salvar: SalvarLancamento,
) {
    /** Transfere [valor] de [origemId] para o [cartao] na [data]. */
    suspend operator fun invoke(
        cartao: Conta,
        fatura: Fatura,
        origemId: Id,
        valor: Money,
        data: LocalDate,
        contexto: ContextoCadastros,
        grupos: List<Grupo>,
    ): ResultadoSalvar {
        val mes = Periodo.MESES[fatura.vencimento.month.number - 1].lowercase()
        val base =
            FormularioLancamento(
                data = data,
                contaId = origemId,
                contaDestinoId = cartao.id,
                descricao = "Fatura ${cartao.nome} de $mes",
                valorTexto = MoedaBr.formatarSemSimbolo(valor),
            )
        val form = TrocaDeTipo.aplicar(base, TipoLancamento.TRANSFERENCIA, contexto.categorias, grupos).comForma(FormaTransacao.PIX)
        return salvar(form, contexto)
    }
}
