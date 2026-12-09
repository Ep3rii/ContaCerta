package br.app.contacerta.domain.model

/**
 * Como a forma de transação foi usada (spec 006). Cada [FormaTransacao] aceita só algumas, com nomes próprios na tela:
 * [NA_HORA] é "à vista" no crédito e "único" no boleto; [PARCELADO] é "carnê" no boleto.
 */
enum class Modalidade { NA_HORA, PARCELADO, AUTOMATICO, AGENDADO }
