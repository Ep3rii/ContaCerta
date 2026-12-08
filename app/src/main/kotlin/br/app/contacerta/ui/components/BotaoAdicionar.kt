package br.app.contacerta.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Botão de texto com o sinal de mais, para criar um item. */
@Composable
fun BotaoAdicionar(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
): Unit = BotaoTextoIcone(Icons.Filled.Add, texto, onClick, modifier)
