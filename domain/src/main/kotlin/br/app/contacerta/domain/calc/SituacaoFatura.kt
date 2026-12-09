package br.app.contacerta.domain.calc

/** Momento da fatura: ainda vai abrir, aberta (recebendo compras), fechada esperando pagamento, ou paga. */
enum class SituacaoFatura { FUTURA, ABERTA, FECHADA, PAGA }
