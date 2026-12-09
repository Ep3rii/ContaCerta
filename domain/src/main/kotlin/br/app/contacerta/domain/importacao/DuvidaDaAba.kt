package br.app.contacerta.domain.importacao

/** Por que o app pergunta antes de importar uma aba (spec 010). */
enum class DuvidaDaAba {
    /** Nenhum cabeçalho reconhecido: a pessoa diz o que é cada coluna. */
    SEM_CABECALHO,

    /** Uma só coluna de valor, sem sinal negativo nem tipo: positivo pode ser entrada ou saída (ex.: fatura). */
    SENTIDO_DO_VALOR,
}
