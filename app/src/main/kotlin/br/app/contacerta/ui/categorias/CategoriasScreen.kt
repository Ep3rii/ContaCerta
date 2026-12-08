package br.app.contacerta.ui.categorias

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Alerta
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.components.LocalOcultarValores
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Identificadores da aba 50/30/20 para testes de UI. */
object TagsCategorias {
    const val REGRA = "regra_503020"
    const val SEM_RECEITAS = "regra_sem_receitas"
    const val ALERTAS = "alertas"
    const val AJUSTAR_METAS = "regra_ajustar_metas"
    const val GUARDAR = "regra_guardar"

    fun faixa(f: FaixaRegra) = "regra_faixa_${f.name}"

    fun categoria(id: Id?) = "despesa_categoria_$id"
}

/** Destinos e ações da aba 50/30/20. */
data class AcoesRegra(
    val onAbrirCategoria: (Id) -> Unit = {},
    val onAjustarMetas: () -> Unit = {},
    val onNovaSaida: () -> Unit = {},
    val onTentarNovamente: () -> Unit = {},
    val periodo: AcoesPeriodo = AcoesPeriodo(),
)

/** Aba 50/30/20 (US6, com o visual da spec 003): regra, alertas e despesas por categoria (toque abre o detalhe). */
@Composable
fun CategoriasScreen(
    onAbrirCategoria: (Id) -> Unit,
    onAjustarMetas: () -> Unit,
    onNovaSaida: () -> Unit,
    viewModel: CategoriasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    CategoriasConteudo(
        estado,
        AcoesRegra(
            onAbrirCategoria,
            onAjustarMetas,
            onNovaSaida,
            viewModel::tentarNovamente,
            AcoesPeriodo(
                viewModel::escolherMes,
                viewModel::escolherAno,
                viewModel::escolherModo,
                viewModel::mover,
                viewModel::escolherDatas,
            ),
        ),
    )
}

/** Conteúdo sem estado (usado também nos screenshots). */
@Composable
fun CategoriasConteudo(
    estado: CategoriasUiState,
    acoes: AcoesRegra = AcoesRegra(),
) {
    Column(Modifier.fillMaxSize()) {
        CabecalhoPeriodo(stringResource(R.string.regra_titulo), estado.periodo, estado.anos, acoes.periodo)
        when {
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = acoes.onTentarNovamente)
            estado.carregando -> Unit
            else ->
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                ) {
                    item { Resumo(estado, acoes) }
                    items(estado.despesas, key = {
                        it.categoriaId ?: it.nome
                    }) { LinhaCategoria(it, estado.totalDespesas, acoes.onAbrirCategoria) }
                }
        }
    }
}

/** Tudo o que vem antes da lista de categorias. */
@Composable
private fun Resumo(
    estado: CategoriasUiState,
    acoes: AcoesRegra,
) {
    val regra = estado.regra
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (regra.semReceitas) {
            Cartao(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.regra_sem_receitas), Modifier.padding(16.dp).testTag(TagsCategorias.SEM_RECEITAS))
            }
        } else {
            CartaoRosca(regra, estado.totalDespesas)
            val escala = escalaBarras(regra)
            regra.faixas.forEach { CartaoFaixa(it, regra, escala) }
            regra.faixa(FaixaRegra.FUTURO)?.let(regra::diferenca)?.takeIf { it.isPositive }?.let { CartaoFuturo(it, acoes.onNovaSaida) }
        }
        OutlinedButton(onClick = acoes.onAjustarMetas, modifier = Modifier.fillMaxWidth().testTag(TagsCategorias.AJUSTAR_METAS)) {
            Text(stringResource(R.string.regra_ajustar_metas))
        }
        CardAlertas(estado.alertas)
        Text(
            stringResource(R.string.categorias_despesas),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (estado.despesas.isEmpty()) Text(stringResource(R.string.categorias_sem_despesas), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FaixaRegra.cor(): Color =
    when (this) {
        FaixaRegra.NECESSIDADES -> MaterialTheme.colorScheme.secondary
        FaixaRegra.DESEJOS -> LocalCoresMarca.current.desejos
        FaixaRegra.FUTURO -> LocalCoresMarca.current.futuro
        FaixaRegra.NENHUMA -> MaterialTheme.colorScheme.outline
    }

/** Rosca com a parte da renda em cada faixa; no centro, quanto da renda foi gasto sem contar o Futuro. */
@Composable
private fun CartaoRosca(
    regra: ResultadoRegra,
    totalDespesas: Money,
) {
    val foraDaRegra = totalDespesas - Money.sum(regra.faixas.map { it.realizado })
    val partes =
        regra.faixas.map { it.faixa to it.realizado } + listOfNotNull((FaixaRegra.NENHUMA to foraDaRegra).takeIf { foraDaRegra.isPositive })
    val gasto = totalDespesas - (regra.faixa(FaixaRegra.FUTURO)?.realizado ?: Money.ZERO)
    Cartao(Modifier.fillMaxWidth().testTag(TagsCategorias.REGRA)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.regra_base, valorTexto(regra.receitas)), style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                    // Gastando mais do que a renda, a volta completa passa a ser o total das despesas.
                    Rosca(partes.map { it.first.cor() to it.second.cents }, maxOf(regra.receitas.cents, totalDespesas.cents))
                    Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LinhaUnica(PercentualBr.formatar(gasto, regra.receitas), MaterialTheme.typography.titleLarge)
                        LinhaUnica(
                            stringResource(R.string.regra_renda_gasta),
                            MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }
                Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    partes.forEach { (faixa, valor) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(10.dp).background(faixa.cor(), CircleShape))
                            Text(
                                stringResource(faixa.rotulo()),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(PercentualBr.formatar(valor, regra.receitas), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Rosca(
    partes: List<Pair<Color, Long>>,
    total: Long,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.fillMaxSize()) {
        val espessura = size.minDimension * 0.13f
        val traco = Stroke(espessura)
        val canto = Offset(espessura / 2, espessura / 2)
        val area = Size(size.width - espessura, size.height - espessura)
        drawArc(trilho, 0f, 360f, useCenter = false, topLeft = canto, size = area, style = traco)
        var inicio = -90f
        partes.forEach { (cor, valor) ->
            val angulo = 360f * valor / total.coerceAtLeast(1)
            drawArc(cor, inicio, angulo, useCenter = false, topLeft = canto, size = area, style = traco)
            inicio += angulo
        }
    }
}

/** Fração da renda que enche as barras: a mesma nas três, com folga depois da maior meta. */
private fun escalaBarras(regra: ResultadoRegra): Float {
    val maiorMeta = regra.faixas.maxOf { it.meta } / 100f * FOLGA_META
    val maiorGasto = regra.faixas.maxOf { it.realizado.cents.toFloat() / regra.receitas.cents }
    return maxOf(maiorMeta, maiorGasto)
}

@Composable
private fun CartaoFaixa(
    f: ResultadoFaixa,
    regra: ResultadoRegra,
    escala: Float,
) {
    val nome = stringResource(f.faixa.rotulo())
    val percentual = PercentualBr.formatar(f.realizado, regra.receitas)
    val meta = stringResource(if (f.faixa == FaixaRegra.FUTURO) R.string.regra_meta_min else R.string.regra_meta_max, f.meta)
    val status = stringResource(if (f.dentroDaMeta) R.string.regra_dentro else R.string.regra_fora)
    val diferenca = valorTexto(regra.diferenca(f))
    val selo =
        when {
            f.dentroDaMeta -> status
            f.faixa == FaixaRegra.FUTURO -> stringResource(R.string.regra_faltam, diferenca)
            else -> stringResource(R.string.regra_acima, diferenca)
        }
    val descricao = stringResource(R.string.regra_faixa_desc, nome, valorTexto(f.realizado), percentual, meta, status)
    val fala = if (f.dentroDaMeta) descricao else "$descricao, $selo"
    Cartao(Modifier.fillMaxWidth().testTag(TagsCategorias.faixa(f.faixa)).clearAndSetSemantics { contentDescription = fala }) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.regra_faixa_titulo, nome, f.meta), style = MaterialTheme.typography.titleSmall)
                Selo(selo, aviso = !f.dentroDaMeta)
            }
            Text(
                stringResource(R.string.regra_valor_de_meta, valorTexto(f.realizado), valorTexto(regra.valorMeta(f)), percentual),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarraComMeta(f.realizado.cents.toFloat() / regra.receitas.cents / escala, f.meta / 100f / escala, f.faixa.cor())
        }
    }
}

@Composable
private fun Selo(
    texto: String,
    aviso: Boolean,
) {
    val marca = LocalCoresMarca.current
    val c = MaterialTheme.colorScheme
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = if (aviso) marca.avisoTexto else c.onPrimaryContainer,
        modifier =
            Modifier
                .background(if (aviso) marca.avisoFundo else c.primaryContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Barra da faixa com um traço vertical na posição da meta. */
@Composable
private fun BarraComMeta(
    fracao: Float,
    meta: Float,
    cor: Color,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val marca = MaterialTheme.colorScheme.onSurface
    val fundo = MaterialTheme.colorScheme.surfaceContainerLowest
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val altura = 8.dp.toPx()
        val topo = (size.height - altura) / 2
        val canto = CornerRadius(altura / 2)
        drawRoundRect(trilho, Offset(0f, topo), Size(size.width, altura), canto)
        drawRoundRect(cor, Offset(0f, topo), Size(size.width * fracao.coerceIn(0f, 1f), altura), canto)
        // O contorno na cor do cartão destaca o traço mesmo sobre uma barra escura.
        val x = size.width * meta.coerceIn(0f, 1f)
        drawRect(fundo, Offset(x - 3.dp.toPx(), topo), Size(6.dp.toPx(), altura))
        drawRect(marca, Offset(x - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
    }
}

/**
 * Quanto falta para a meta do Futuro. Leva a uma nova saída, e não a uma transferência: transferências entre
 * contas próprias ficam fora da regra (FR-008).
 */
@Composable
private fun CartaoFuturo(
    falta: Money,
    onNovaSaida: () -> Unit,
) {
    val marca = LocalCoresMarca.current
    Surface(
        onClick = onNovaSaida,
        shape = MaterialTheme.shapes.large,
        color = marca.destaque,
        contentColor = marca.sobreDestaque,
        border = BorderStroke(1.dp, marca.bordaDestaque),
        modifier = Modifier.fillMaxWidth().testTag(TagsCategorias.GUARDAR),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = CoresEscuras.entrada)
            Column {
                Text(stringResource(R.string.regra_guardar, valorTexto(falta)), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.regra_guardar_como),
                    style = MaterialTheme.typography.bodySmall,
                    color = marca.sobreDestaqueSuave,
                )
            }
        }
    }
}

@Composable
private fun CardAlertas(alertas: List<Alerta>) {
    Cartao(Modifier.fillMaxWidth().testTag(TagsCategorias.ALERTAS)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.alertas_titulo),
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.semantics {
                        heading()
                    },
            )
            alertas.forEach { a ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (a is Alerta.Neutro || a is Alerta.Sobrou) Icons.Filled.Info else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(textoAlerta(a), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Texto de um alerta (regra A1), com os valores ocultos quando "Ocultar valores" estiver ligado. */
@Composable
fun textoAlerta(a: Alerta): String =
    when (a) {
        is Alerta.GastouAMais -> stringResource(R.string.alerta_gastou_a_mais, valorTexto(a.diferenca))
        is Alerta.Sobrou -> stringResource(R.string.alerta_sobrou, valorTexto(a.valor))
        is Alerta.MaiorCategoria -> stringResource(R.string.alerta_maior_categoria, a.nome, PercentualBr.formatar(a.valor, a.totalDespesas))
        is Alerta.FuturoAbaixo -> stringResource(R.string.alerta_futuro_abaixo, PercentualBr.formatar(a.realizado, a.receitas), a.meta)
        is Alerta.NecessidadesAcima ->
            stringResource(
                R.string.alerta_necessidades_acima,
                PercentualBr.formatar(a.realizado, a.receitas),
                a.meta,
            )
        Alerta.Neutro -> stringResource(R.string.alerta_neutro)
    }

@Composable
private fun valorTexto(valor: Money): String = if (LocalOcultarValores.current) OCULTO else MoedaBr.formatar(valor)

@Composable
private fun LinhaCategoria(
    c: TotalCategoria,
    total: Money,
    onAbrir: (Id) -> Unit,
) {
    val abrir = stringResource(R.string.categoria_detalhe_abrir, c.nome)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = c.categoriaId != null, onClickLabel = abrir) { c.categoriaId?.let(onAbrir) }
            .padding(vertical = 10.dp)
            .testTag(TagsCategorias.categoria(c.categoriaId)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(c.nome, style = MaterialTheme.typography.bodyLarge)
            Text(PercentualBr.formatar(c.valor, total), style = MaterialTheme.typography.bodySmall)
        }
        ValorMonetario(c.valor, estilo = EstiloValor.SAIDA, umaLinha = true)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

private const val FOLGA_META = 1.2f
private const val OCULTO = "R$ ••••"
