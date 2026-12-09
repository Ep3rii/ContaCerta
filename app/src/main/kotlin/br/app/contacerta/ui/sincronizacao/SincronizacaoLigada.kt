package br.app.contacerta.ui.sincronizacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.data.arquivonuvem.ErroVinculo
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.Selo
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloSecao
import br.app.contacerta.ui.components.formatarInstante

/** Arquivo em uso, situação, saída para os problemas e os ajustes. */
@Composable
internal fun SincronizacaoLigada(
    vinculo: VinculoNuvem,
    estado: SincronizacaoUiState,
    acoes: AcoesSincronizacao,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TituloSecao(vinculo.servico.ifEmpty { stringResource(R.string.sync_servico_outro) }, Modifier.weight(1f))
                val aviso = estado.situacao == SituacaoSincronizacao.ERRO || estado.situacao == SituacaoSincronizacao.PENDENTE
                Selo(
                    stringResource(estado.situacao.texto),
                    aviso,
                    Modifier.testTag(TagsSincronizacao.SITUACAO).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            TextoCorpo(vinculo.nomeArquivo)
            TextoApoio(
                if (vinculo.ultimaGravacao == 0L) {
                    stringResource(R.string.sync_ultima_nunca)
                } else {
                    stringResource(R.string.sync_ultima, formatarInstante(vinculo.ultimaGravacao))
                },
            )
        }
    }
    Saida(vinculo, acoes)
    TextoApoio(
        stringResource(
            if (estado.situacao ==
                SituacaoSincronizacao.PENDENTE
            ) {
                R.string.sync_pendente_texto
            } else {
                R.string.sync_automatica
            },
        ),
    )
    val livre = !estado.ocupado
    BotaoPrincipal(stringResource(R.string.sync_atualizar), acoes.onAtualizar, Modifier.testTag(TagsSincronizacao.ATUALIZAR), ativo = livre)
    Cartao(Modifier.fillMaxWidth()) {
        LinhaNavegacao(
            stringResource(R.string.sync_trocar_arquivo),
            acoes.onTrocarArquivo,
            Modifier.testTag(TagsSincronizacao.TROCAR_ARQUIVO),
        )
        DivisorCartao()
        LinhaNavegacao(stringResource(R.string.sync_trocar_senha), acoes.onTrocarSenha, Modifier.testTag(TagsSincronizacao.TROCAR_SENHA))
        DivisorCartao()
        LinhaNavegacao(
            stringResource(R.string.sync_desligar),
            acoes.onDesligar,
            Modifier.testTag(TagsSincronizacao.DESLIGAR),
            perigo = true,
        )
    }
}

/** O que a pessoa pode fazer quando o problema não se resolve sozinho (US3-2, US3-3). */
@Composable
private fun Saida(
    vinculo: VinculoNuvem,
    acoes: AcoesSincronizacao,
) {
    when (vinculo.erro) {
        ErroVinculo.EXCLUSAO_EM_MASSA -> {
            BotaoPrincipal(stringResource(R.string.sync_manter, vinculo.exclusoes), acoes.onManter)
            BotaoContorno(stringResource(R.string.sync_aceitar_exclusoes), acoes.onAceitarExclusoes)
        }
        ErroVinculo.SENHA -> BotaoPrincipal(stringResource(R.string.sync_digitar_senha), acoes.onDigitarSenha)
        ErroVinculo.SEM_ACESSO, ErroVinculo.NAO_RECONHECIDO -> {
            BotaoContorno(stringResource(R.string.sync_escolher_de_novo), acoes.onJaTenho)
            BotaoContorno(stringResource(R.string.sync_criar_outro), acoes.onCriar)
        }
        ErroVinculo.FALHA, null -> Unit
    }
}
