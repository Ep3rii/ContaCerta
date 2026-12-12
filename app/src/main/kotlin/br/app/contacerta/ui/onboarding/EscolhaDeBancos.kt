package br.app.contacerta.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.OpcaoBanco
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloTela

/**
 * Segunda etapa da lista sugerida (spec 016): a pessoa marca só os bancos que usa, para não começar com contas
 * paradas. Nenhum também vale: as categorias entram e as contas ficam para depois.
 */
@Composable
internal fun EscolhaDeBancos(
    marcados: Set<String>,
    processando: Boolean,
    falha: Boolean,
    acoes: AcoesBancos,
) {
    BackHandler(onBack = acoes.onVoltar)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TituloTela(stringResource(R.string.bancos_titulo))
        TextoApoio(stringResource(R.string.bancos_texto))
        TextoApoio(stringResource(R.string.bancos_categorias))
        if (falha) TextoErro(stringResource(R.string.onboarding_erro))
        Cartao(Modifier.fillMaxWidth()) {
            ListaSugerida.opcoesDeConta.forEachIndexed { i, (nome, cor) ->
                if (i > 0) DivisorCartao()
                val rotulo = if (nome == ListaSugerida.CARTEIRA) stringResource(R.string.bancos_carteira) else nome
                OpcaoBanco(rotulo, cor, nome in marcados) { acoes.onAlternar(nome) }
            }
        }
        val todos = marcados.size == ListaSugerida.opcoesDeConta.size
        BotaoTexto(
            stringResource(if (todos) R.string.bancos_desmarcar_todos else R.string.bancos_marcar_todos),
            acoes.onMarcarTodos,
            Modifier.testTag(TagsBancos.TODOS),
        )
        BotaoPrincipal(
            if (marcados.isEmpty()) {
                stringResource(R.string.bancos_continuar_sem)
            } else {
                pluralStringResource(R.plurals.bancos_continuar, marcados.size, marcados.size)
            },
            acoes.onContinuar,
            Modifier.testTag(TagsBancos.CONTINUAR),
            ativo = !processando,
        )
        BotaoTexto(stringResource(R.string.voltar), acoes.onVoltar, ativo = !processando)
    }
}
