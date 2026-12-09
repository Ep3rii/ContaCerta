package br.app.contacerta.ui.importar

import br.app.contacerta.domain.importacao.Correcoes
import br.app.contacerta.domain.importacao.ModoImportacao

/** Ações da tela de importação (permitem montar o conteúdo sem ViewModel nos testes de screenshot). */
data class AcoesImportar(
    val escolherArquivo: () -> Unit = {},
    val escolherModo: (ModoImportacao) -> Unit = {},
    val cancelar: () -> Unit = {},
    val importar: () -> Unit = {},
    val voltarDaConfirmacao: () -> Unit = {},
    val recomecar: () -> Unit = {},
    val pedirDesfazer: () -> Unit = {},
    val confirmarDesfazer: () -> Unit = {},
    val cancelarDesfazer: () -> Unit = {},
    val editarMapa: ((EdicaoDoMapa) -> EdicaoDoMapa) -> Unit = {},
    val confirmarMapa: () -> Unit = {},
    val ajustarColunas: () -> Unit = {},
    val corrigir: ((Correcoes) -> Correcoes) -> Unit = {},
)
