package br.app.contacerta.domain.importacao

/** Uma aba de planilha: nome e linhas, na ordem do arquivo. As linhas podem ser lidas sob demanda. */
class AbaPlanilha(
    val nome: String,
    val linhas: Sequence<List<Celula>>,
)
