package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Apresentação da primeira abertura: logo, título, texto e os pontos fortes do app, no cartão escuro da marca. */
@Composable
fun CartaoBoasVindas(
    titulo: String,
    texto: String,
    pontos: List<Pair<ImageVector, String>>,
) {
    val marca = LocalCoresMarca.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = marca.destaque,
        contentColor = marca.sobreDestaque,
        border = BorderStroke(1.dp, marca.bordaDestaque),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // O "C" do logo tem a cor do cartão: o logo fica num círculo da cor da tela, que contrasta nos dois temas.
            Box(
                Modifier.size(56.dp).background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                LogoContaCerta(Modifier.size(36.dp))
            }
            Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = marca.sobreDestaqueSuave)
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pontos.forEach { (icone, frase) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(icone, contentDescription = null, tint = marca.sobreDestaqueSuave, modifier = Modifier.size(18.dp))
                        Text(frase, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
