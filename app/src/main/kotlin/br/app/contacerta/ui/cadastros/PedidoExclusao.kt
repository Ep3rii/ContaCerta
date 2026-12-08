package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Id

/** Pedido de exclusão em andamento: o cadastro, quantos lançamentos o usam e os destinos possíveis. */
data class PedidoExclusao(
    val id: Id,
    val nome: String,
    val usos: Int,
    /** Destinos possíveis (id, nome), sem o próprio cadastro. */
    val destinos: List<Pair<Id, String>>,
    /** `true` quando é permitido não escolher destino (subcategoria → "Sem subcategoria"). */
    val destinoOpcional: Boolean = false,
)
