package br.app.contacerta.data.arquivonuvem

import java.io.IOException

/** O arquivo apagaria boa parte dos lançamentos deste aparelho: a pessoa decide antes. */
class ExclusaoEmMassaException(
    val quantidade: Int,
) : IOException("Exclusão em massa: $quantidade lançamentos; esperado confirmar com a pessoa")
