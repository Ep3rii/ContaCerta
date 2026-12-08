package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import kotlinx.datetime.LocalDate

/** Lançamento na conta Nubank, com os campos que os testes da lista variam. */
internal fun lancamentoDeTeste(
    id: String,
    data: LocalDate = LocalDate(2026, 3, 10),
    entrada: Long = 0,
    saida: Long = 0,
    te: Long = 0,
    ts: Long = 0,
    tid: String? = null,
    conta: String = Dados.nubank.id,
    vinc: String? = null,
    tipo: TipoLancamento = TipoLancamento.SAIDA,
): Lancamento =
    Lancamento(
        id,
        data,
        tipo,
        conta,
        vinc,
        "Desc $id",
        Dados.alimentacao.id,
        null,
        Dados.necessidades.id,
        Money(entrada),
        Money(saida),
        Money(te),
        Money(ts),
        transferenciaId = tid,
        ehTransferencia = tid != null,
    )
