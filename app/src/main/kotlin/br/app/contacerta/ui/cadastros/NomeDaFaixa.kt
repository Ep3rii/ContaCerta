package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra

/** Configuração da regra 50/30/20 vista por todas as telas, com os nomes que a pessoa deu às faixas (spec 008). */
val LocalConfigRegra = compositionLocalOf { ConfigUsuario() }

/** Nome da faixa no app: o escolhido pela pessoa ou, sem escolha, o padrão. */
@Composable
fun FaixaRegra.nome(): String = LocalConfigRegra.current.nome(this) ?: stringResource(rotulo())
