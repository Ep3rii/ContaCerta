package br.app.contacerta.domain.model

/** Forma de pagamento ou recebimento de um lançamento (spec 006, US2), com as modalidades que cada uma aceita. */
enum class FormaTransacao(
    val modalidades: List<Modalidade>,
) {
    PIX(listOf(Modalidade.NA_HORA, Modalidade.AGENDADO, Modalidade.PARCELADO)),
    DEBITO(listOf(Modalidade.NA_HORA, Modalidade.AUTOMATICO, Modalidade.PARCELADO)),
    CREDITO(listOf(Modalidade.NA_HORA, Modalidade.PARCELADO)),
    BOLETO(listOf(Modalidade.NA_HORA, Modalidade.PARCELADO)),
}
