package br.app.contacerta.domain.model

/** Tipo derivado do lançamento (regra L1 do data-model). `MISTO` só ocorre por importação. */
enum class TipoLancamento { ENTRADA, SAIDA, TRANSFERENCIA, MISTO }
