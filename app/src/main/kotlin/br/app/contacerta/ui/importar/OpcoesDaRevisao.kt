package br.app.contacerta.ui.importar

import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.repo.CadastroRepository
import kotlinx.coroutines.flow.first

/** Categorias e contas que já existem no app, oferecidas no lugar das novas na revisão (spec 011). */
data class OpcoesDaRevisao(
    val categorias: List<String> = emptyList(),
    val contas: List<String> = emptyList(),
) {
    companion object {
        /** As categorias (menos as de transferência) e contas ativas de [cadastros]. */
        suspend fun de(cadastros: CadastroRepository): OpcoesDaRevisao =
            OpcoesDaRevisao(
                categorias =
                    cadastros.observarCategorias().first()
                        .filter { !it.arquivada && it.tipo != TipoCategoria.TRANSFERENCIA }
                        .map { it.nome },
                contas = cadastros.observarContas().first().filterNot { it.arquivada }.map { it.nome },
            )
    }
}
