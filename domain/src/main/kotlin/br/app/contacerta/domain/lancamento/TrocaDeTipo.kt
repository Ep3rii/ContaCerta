package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.regra.GrupoInterno

/** Ajustes do formulário quando o tipo ou a categoria muda. */
object TrocaDeTipo {
    private const val CATEGORIA_TRANSF_SAIDA = "TRANSF SAIDA"

    /**
     * Formulário no novo [tipo]: limpa a categoria incompatível, escolhe a categoria padrão de uma transferência e
     * refaz o grupo, para a regra de uma saída não ficar numa entrada (nem o contrário). A modalidade que o novo tipo não
     * aceita, como o parcelado numa entrada, volta para "na hora".
     */
    fun aplicar(
        form: FormularioLancamento,
        tipo: TipoLancamento,
        categorias: List<Categoria>,
        grupos: List<Grupo>,
    ): FormularioLancamento {
        if (form.tipo == tipo) return form
        val mantida = categorias.firstOrNull { it.id == form.categoriaId && CategoriasCompativeis.compativel(tipo, it.tipo) }
        val ehTransferencia = tipo == TipoLancamento.TRANSFERENCIA
        val categoria = mantida ?: if (ehTransferencia) padraoDeTransferencia(categorias) else null
        return form.copy(
            tipo = tipo,
            contaDestinoId = form.contaDestinoId.takeIf { ehTransferencia },
            categoriaId = categoria?.id,
            subcategoriaId = form.subcategoriaId.takeIf { mantida != null },
            grupoId = grupo(tipo, categoria, grupos),
        ).let { novo -> novo.forma?.let(novo::comForma) ?: novo }
    }

    /** Grupo padrão da [categoria]; sem ele, uma saída fica sem grupo, para a pessoa escolher a faixa da regra. */
    fun grupo(
        tipo: TipoLancamento,
        categoria: Categoria?,
        grupos: List<Grupo>,
    ): Id? =
        categoria?.grupoPadraoId ?: when (tipo) {
            TipoLancamento.ENTRADA -> GrupoInterno.RECEITA.em(grupos)?.id
            TipoLancamento.TRANSFERENCIA -> GrupoInterno.TRANSFERENCIA.em(grupos)?.id
            TipoLancamento.SAIDA, TipoLancamento.MISTO -> null
        }

    private fun padraoDeTransferencia(categorias: List<Categoria>): Categoria? {
        val ativas = categorias.filter { !it.arquivada && it.tipo == TipoCategoria.TRANSFERENCIA }
        return ativas.firstOrNull { it.nome.equals(CATEGORIA_TRANSF_SAIDA, ignoreCase = true) } ?: ativas.firstOrNull()
    }
}
