package br.app.contacerta.ui.categorias

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LocalOcultarValores
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

/** Identificadores da aba Categorias para testes de UI. */
object TagsCategorias {
    const val REGRA = "regra_503020"
    const val SEM_RECEITAS = "regra_sem_receitas"
    const val ALERTAS = "alertas"
    const val AJUSTAR_METAS = "regra_ajustar_metas"

    fun faixa(f: FaixaRegra) = "regra_faixa_${f.name}"

    fun categoria(id: Id?) = "despesa_categoria_$id"
}

/** Aba Categorias (US6): regra 50/30/20, alertas e despesas por categoria (toque abre o detalhe). */
@Composable
fun CategoriasScreen(
    onAbrirCategoria: (Id) -> Unit,
    onAjustarMetas: () -> Unit,
    viewModel: CategoriasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SeletorPeriodoBar(estado.periodo, estado.anos, viewModel::escolherMes, viewModel::escolherAno)
        CategoriasConteudo(estado, onAbrirCategoria, onAjustarMetas, viewModel::tentarNovamente)
    }
}

/** Conteúdo sem estado (usado também nos screenshots). */
@Composable
fun CategoriasConteudo(
    estado: CategoriasUiState,
    onAbrirCategoria: (Id) -> Unit,
    onAjustarMetas: () -> Unit,
    onTentarNovamente: () -> Unit = {},
) {
    when {
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando -> Box(Modifier.fillMaxSize())
        else ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { CardRegra(estado.regra, onAjustarMetas) }
                item { CardAlertas(estado.alertas) }
                item {
                    Text(
                        stringResource(R.string.categorias_despesas),
                        style = MaterialTheme.typography.titleMedium,
                        modifier =
                            Modifier.semantics {
                                heading()
                            },
                    )
                }
                if (estado.despesas.isEmpty()) {
                    item { Text(stringResource(R.string.categorias_sem_despesas), style = MaterialTheme.typography.bodyMedium) }
                }
                items(estado.despesas, key = { it.categoriaId ?: it.nome }) { LinhaCategoria(it, estado.totalDespesas, onAbrirCategoria) }
            }
    }
}

@Composable
private fun CardRegra(
    regra: ResultadoRegra,
    onAjustarMetas: () -> Unit,
) {
    ElevatedCard(Modifier.fillMaxWidth().testTag(TagsCategorias.REGRA)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.regra_titulo),
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.semantics {
                        heading()
                    },
            )
            if (regra.semReceitas) {
                Text(stringResource(R.string.regra_sem_receitas), modifier = Modifier.testTag(TagsCategorias.SEM_RECEITAS))
            } else {
                Text(stringResource(R.string.regra_base, valorTexto(regra.receitas)), style = MaterialTheme.typography.bodySmall)
                regra.faixas.forEach { LinhaFaixa(it, regra.receitas) }
            }
            TextButton(onClick = onAjustarMetas, modifier = Modifier.testTag(TagsCategorias.AJUSTAR_METAS)) {
                Text(stringResource(R.string.regra_ajustar_metas))
            }
        }
    }
}

@Composable
private fun LinhaFaixa(
    f: ResultadoFaixa,
    receitas: Money,
) {
    val cores = LocalCoresFinanceiras.current
    val nome = stringResource(f.faixa.rotulo())
    val percentual = PercentualBr.formatar(f.realizado, receitas)
    val meta = stringResource(if (f.faixa == FaixaRegra.FUTURO) R.string.regra_meta_min else R.string.regra_meta_max, f.meta)
    val status = stringResource(if (f.dentroDaMeta) R.string.regra_dentro else R.string.regra_fora)
    val descricao = stringResource(R.string.regra_faixa_desc, nome, valorTexto(f.realizado), percentual, meta, status)
    Column(
        Modifier.fillMaxWidth().testTag(TagsCategorias.faixa(f.faixa)).clearAndSetSemantics { contentDescription = descricao },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(nome, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(percentual, style = MaterialTheme.typography.titleSmall)
        }
        val fracao = (PercentualBr.basisPoints(f.realizado, receitas) / BASIS_POINTS_100).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { fracao },
            color = if (f.dentroDaMeta) cores.entrada else cores.saida,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                if (f.dentroDaMeta) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (f.dentroDaMeta) cores.entrada else cores.saida,
                modifier = Modifier.size(18.dp),
            )
            Text(status, style = MaterialTheme.typography.bodySmall, color = if (f.dentroDaMeta) cores.entrada else cores.saida)
            Text("• $meta", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            ValorMonetario(f.realizado, textStyle = MaterialTheme.typography.bodySmall, umaLinha = true)
        }
    }
}

@Composable
private fun CardAlertas(alertas: List<Alerta>) {
    OutlinedCard(Modifier.fillMaxWidth().testTag(TagsCategorias.ALERTAS)) {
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

private const val BASIS_POINTS_100 = 10_000f
private const val OCULTO = "R$ ••••"
