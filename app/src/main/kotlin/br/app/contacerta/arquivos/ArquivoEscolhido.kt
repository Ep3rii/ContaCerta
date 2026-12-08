package br.app.contacerta.arquivos

import java.io.File

/** Cópia local de um arquivo escolhido pelo usuário, com o nome original (que dá a extensão). */
data class ArquivoEscolhido(
    val arquivo: File,
    val nome: String,
)
