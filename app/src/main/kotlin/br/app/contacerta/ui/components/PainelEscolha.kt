package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable

/**
 * Lista de escolha do ContaCerta, que sobe do rodapé (spec 006, US6). [opcoes] são pares (valor, nome); cada opção tem a
 * tag `"$tag:$valor"`. Escolher fecha o painel. Listas longas podem ser filtradas pelo nome, sem diferenciar acentos.
 */
@Composable
fun <T> PainelEscolha(
    titulo: String,
    opcoes: List<Pair<T, String>>,
    selecionado: T?,
    onEscolher: (T) -> Unit,
    onFechar: () -> Unit,
    tag: String,
) {
    PainelInferior(onFechar) {
        ListaEscolha(
            titulo,
            opcoes,
            selecionado,
            {
                onEscolher(it)
                onFechar()
            },
            tag,
        )
    }
}
