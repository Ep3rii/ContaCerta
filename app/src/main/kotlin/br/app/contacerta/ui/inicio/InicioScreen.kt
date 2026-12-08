package br.app.contacerta.ui.inicio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Identificadores do Início para testes de UI. */
object TagsInicio {
    const val MENU = "inicio_menu"
    const val NUVEM = "inicio_nuvem"
    const val VER_TODAS = "inicio_ver_todas"

    fun acao(tipo: TipoLancamento) = "inicio_acao_${tipo.name}"
}

/** Destinos alcançados a partir do Início. */
data class AcoesInicio(
    val onNovo: (TipoLancamento) -> Unit = {},
    val onEditar: (String) -> Unit = {},
    val onRelatorios: () -> Unit = {},
    val onRegra: () -> Unit = {},
    val onContas: () -> Unit = {},
    val onVerTodas: () -> Unit = {},
    val onNuvem: () -> Unit = {},
    val onMenu: () -> Unit = {},
)

/** Início (spec 003, US2): saldo, mês atual, ações rápidas, regra 50/30/20 e últimas transações. */
@Composable
fun InicioScreen(
    acoes: AcoesInicio,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.conferirNuvem() }
    InicioConteudo(estado, acoes, viewModel::tentarNovamente)
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun InicioConteudo(
    estado: InicioUiState,
    acoes: AcoesInicio,
    onTentarNovamente: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Cabecalho(estado, acoes)
        when {
            estado.carregando -> Unit
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            else -> {
                CartaoSaldo(estado, acoes)
                AcoesRapidas(acoes.onNovo)
                CartaoRegra(estado.regra, acoes.onRegra)
                Ultimas(estado.ultimas, acoes)
            }
        }
    }
}

@Composable
private fun Cabecalho(
    estado: InicioUiState,
    acoes: AcoesInicio,
) {
    // Com a fonte ampliada (FR-037), o selo da nuvem desce para a linha de baixo.
    val seloAbaixo = LocalDensity.current.fontScale > FONTE_AMPLIADA
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(Modifier.size(34.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                if (!estado.carregando) {
                    Text(
                        stringResource(estado.saudacao.texto()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinhaUnica(
                        "${Periodo.MESES[estado.mes.mes - 1]} ${estado.mes.ano}",
                        MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                        Modifier.semantics { heading() },
                    )
                }
            }
            if (!seloAbaixo) SeloNuvem(estado.nuvemLigada, acoes.onNuvem)
            IconButton(onClick = acoes.onMenu, modifier = Modifier.testTag(TagsInicio.MENU)) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.inicio_menu))
            }
        }
        if (seloAbaixo) SeloNuvem(estado.nuvemLigada, acoes.onNuvem)
    }
}

@Composable
private fun SeloNuvem(
    ligada: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(TagsInicio.NUVEM),
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val cor = if (ligada) LocalCoresMarca.current.logoSinal else MaterialTheme.colorScheme.outline
            Box(Modifier.size(8.dp).background(cor, CircleShape))
            Text(
                stringResource(if (ligada) R.string.inicio_nuvem_ligada else R.string.inicio_so_aparelho),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

/** Logo do ContaCerta: um "C" com o sinal de conferido. */
@Composable
private fun Logo(modifier: Modifier) {
    val cores = LocalCoresMarca.current
    Canvas(modifier) {
        val u = size.width / LADO_LOGO

        fun ponto(
            x: Float,
            y: Float,
        ) = Offset((x - MARGEM_LOGO) * u, (y - MARGEM_LOGO) * u)
        val traco = Stroke(13 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(cores.logoLetra, -58f, -244f, useCenter = false, topLeft = ponto(18f, 19f), size = Size(62 * u, 62 * u), style = traco)
        val sinal =
            Path().apply {
                ponto(47f, 50f).let { moveTo(it.x, it.y) }
                ponto(58f, 61f).let { lineTo(it.x, it.y) }
                ponto(84f, 35f).let { lineTo(it.x, it.y) }
            }
        drawPath(sinal, cores.logoSinal, style = traco)
    }
}

@Composable
private fun CartaoSaldo(
    estado: InicioUiState,
    acoes: AcoesInicio,
) {
    val marca = LocalCoresMarca.current
    // O cartão é escuro nos dois temas, então usa sempre os tons de valores do tema escuro.
    CompositionLocalProvider(LocalCoresFinanceiras provides CoresEscuras) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = marca.destaque,
            contentColor = marca.sobreDestaque,
            border = BorderStroke(1.dp, marca.bordaDestaque),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = acoes.onContas)
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                ) {
                    TextoSuave(stringResource(R.string.inicio_saldo_total))
                    ValorMonetario(
                        estado.saldoTotal,
                        textStyle = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        umaLinha = true,
                    )
                    TextoSuave(pluralStringResource(R.plurals.inicio_contas, estado.contas, estado.contas) + " ›")
                }
                HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Color.White.copy(alpha = 0.14f))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = acoes.onRelatorios)
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ValorDoMes(R.string.vg_receitas, estado.receitas, EstiloValor.ENTRADA, "+ ", Modifier.weight(1f))
                    ValorDoMes(R.string.vg_despesas, estado.despesas, EstiloValor.SAIDA, "− ", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TextoSuave(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = LocalCoresMarca.current.sobreDestaqueSuave)
}

@Composable
private fun ValorDoMes(
    rotulo: Int,
    valor: Money,
    estilo: EstiloValor,
    sinal: String,
    modifier: Modifier,
) {
    Column(modifier) {
        TextoSuave(stringResource(R.string.inicio_no_mes, stringResource(rotulo)))
        ValorMonetario(
            valor,
            estilo = estilo,
            prefixo = if (valor.isZero) "" else sinal,
            textStyle = MaterialTheme.typography.titleMedium,
            umaLinha = true,
        )
    }
}

@Composable
private fun AcoesRapidas(onNovo: (TipoLancamento) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val m = Modifier.weight(1f)
        Acao(
            R.string.inicio_entrada,
            Icons.Filled.SouthWest,
            c.primaryContainer to c.primary,
            m.testTag(TagsInicio.acao(TipoLancamento.ENTRADA)),
        ) {
            onNovo(TipoLancamento.ENTRADA)
        }
        Acao(R.string.inicio_saida, Icons.Filled.NorthEast, c.errorContainer to c.error, m.testTag(TagsInicio.acao(TipoLancamento.SAIDA))) {
            onNovo(TipoLancamento.SAIDA)
        }
        Acao(
            R.string.inicio_transferir,
            Icons.Filled.SwapHoriz,
            c.tertiaryContainer to c.tertiary,
            m.testTag(TagsInicio.acao(TipoLancamento.TRANSFERENCIA)),
        ) { onNovo(TipoLancamento.TRANSFERENCIA) }
    }
}

@Composable
private fun Acao(
    rotulo: Int,
    icone: ImageVector,
    cores: Pair<Color, Color>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(40.dp).background(cores.first, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = null, tint = cores.second, modifier = Modifier.size(22.dp))
            }
            LinhaUnica(stringResource(rotulo), MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun CartaoRegra(
    regra: ResultadoRegra,
    onDetalhes: () -> Unit,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TituloComAcao(R.string.inicio_regra, R.string.inicio_ver_detalhes, onDetalhes)
            if (regra.semReceitas) {
                Text(stringResource(R.string.inicio_regra_sem_receitas), style = MaterialTheme.typography.bodyMedium)
            } else {
                regra.faixas.forEach { Faixa(it, regra.receitas) }
            }
        }
    }
}

@Composable
private fun Faixa(
    f: ResultadoFaixa,
    receitas: Money,
) {
    val marca = LocalCoresMarca.current
    val cor =
        when (f.faixa) {
            FaixaRegra.DESEJOS -> marca.desejos
            FaixaRegra.FUTURO -> marca.futuro
            else -> MaterialTheme.colorScheme.secondary
        }
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Com a fonte ampliada, o percentual desce para a linha de baixo em vez de quebrar o nome.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(f.faixa.rotulo()), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.inicio_faixa, PercentualBr.formatar(f.realizado, receitas), f.meta),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { (f.realizado.cents.toFloat() / receitas.cents).coerceIn(0f, 1f) },
            color = cor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(6.dp).clearAndSetSemantics {},
        )
    }
}

@Composable
private fun Ultimas(
    itens: List<ItemLancamento>,
    acoes: AcoesInicio,
) {
    Column {
        TituloComAcao(R.string.inicio_ultimas, R.string.inicio_ver_todas, acoes.onVerTodas, Modifier.testTag(TagsInicio.VER_TODAS))
        if (itens.isEmpty()) Text(stringResource(R.string.inicio_sem_transacoes), style = MaterialTheme.typography.bodyMedium)
        itens.forEach { Transacao(it, acoes.onEditar) }
    }
}

@Composable
private fun Transacao(
    item: ItemLancamento,
    onEditar: (String) -> Unit,
) {
    val (estilo, sinal) =
        when (item.tipo) {
            TipoItem.ENTRADA -> EstiloValor.ENTRADA to "+ "
            TipoItem.SAIDA -> EstiloValor.SAIDA to "− "
            TipoItem.TRANSFERENCIA -> EstiloValor.TRANSFERENCIA to ""
            TipoItem.MISTO -> EstiloValor.SINAL to ""
        }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onEditar(item.id) }
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Sigla(item)
        Column(Modifier.weight(1f)) {
            Text(item.descricao, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                item.transferenciaDePara?.let { (de, para) -> stringResource(R.string.transferencia_de_para, de, para) } ?: item.detalhe,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ValorMonetario(item.valor, estilo = estilo, prefixo = sinal, textStyle = MaterialTheme.typography.titleSmall)
    }
}

/** Duas letras da categoria, só decorativas: ela já aparece por extenso ao lado. */
@Composable
private fun Sigla(item: ItemLancamento) {
    val c = MaterialTheme.colorScheme
    val (fundo, cor) =
        when (item.tipo) {
            TipoItem.ENTRADA -> c.primaryContainer to c.onPrimaryContainer
            TipoItem.SAIDA -> c.errorContainer to c.onErrorContainer
            else -> c.tertiaryContainer to c.onTertiaryContainer
        }
    Box(Modifier.size(38.dp).background(fundo, MaterialTheme.shapes.small).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val sigla = if (item.tipo == TipoItem.TRANSFERENCIA) SIGLA_TRANSFERENCIA else item.detalhe.take(2).uppercase()
        LinhaUnica(sigla, MaterialTheme.typography.labelLarge.copy(color = cor))
    }
}

@Composable
private fun TituloComAcao(
    titulo: Int,
    acao: Int,
    onAcao: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        TextButton(onClick = onAcao, modifier = modifier) { Text(stringResource(acao)) }
    }
}

/** Texto curto que encolhe até caber numa linha (fonte ampliada — FR-037). */
@Composable
private fun LinhaUnica(
    texto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        texto,
        style = estilo,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = estilo.fontSize),
        modifier = modifier,
    )
}

private fun Saudacao.texto(): Int =
    when (this) {
        Saudacao.BOM_DIA -> R.string.inicio_bom_dia
        Saudacao.BOA_TARDE -> R.string.inicio_boa_tarde
        Saudacao.BOA_NOITE -> R.string.inicio_boa_noite
    }

private const val FONTE_AMPLIADA = 1.15f
private const val SIGLA_TRANSFERENCIA = "TR"

// A logo foi desenhada numa área de 82 unidades, a partir de (9, 9).
private const val LADO_LOGO = 82f
private const val MARGEM_LOGO = 9f
