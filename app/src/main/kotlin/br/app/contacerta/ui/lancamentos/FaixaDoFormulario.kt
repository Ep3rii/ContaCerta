package br.app.contacerta.ui.lancamentos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.components.LinhaFaixaEscolhida
import br.app.contacerta.ui.components.SeletorFaixaRegra

/**
 * Faixa da regra de uma saída (spec 017, P1): se a categoria já define a faixa, uma linha compacta com "Mudar"; as
 * quatro opções aparecem quando a categoria pede a escolha em cada lançamento, quando falta escolher, ou depois de
 * "Mudar". Trocar de categoria volta à linha compacta. Sem categoria, nada aparece: a faixa vem dela (spec 021, R2).
 */
@Composable
internal fun FaixaDoFormulario(
    estado: FormUiState,
    onFaixa: (FaixaRegra) -> Unit,
) {
    val f = estado.form
    if (f.categoriaId == null) return
    var mudando by rememberSaveable(f.categoriaId) { mutableStateOf(false) }
    val definidaPelaCategoria = estado.categorias.firstOrNull { it.id == f.categoriaId }?.grupoPadraoId != null
    val faixa = estado.faixa
    val erro = estado.erro(CampoLancamento.GRUPO)
    val compacta = definidaPelaCategoria && erro == null && !mudando
    if (compacta && faixa != null) {
        LinhaFaixaEscolhida(faixa.nome(), onMudar = { mudando = true })
    } else {
        SeletorFaixaRegra(
            faixa,
            erro,
            mostrar = estado.erros.keys == setOf(CampoLancamento.GRUPO),
            onFaixa = onFaixa,
            tag = TagsFormulario::faixa,
        )
    }
}
