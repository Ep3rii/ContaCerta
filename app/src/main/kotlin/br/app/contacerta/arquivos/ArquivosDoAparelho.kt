package br.app.contacerta.arquivos

import java.io.File
import java.io.OutputStream

/** Acesso a arquivos fora do app: seletor de arquivos do Android (SAF) e compartilhamento (FR-022, FR-024). */
interface ArquivosDoAparelho {
    /** Copia o documento [uri] para o cache do app, para ler com acesso aleatório (.xlsx). */
    suspend fun copiarParaCache(uri: String): ArquivoEscolhido

    /** Abre para escrita o documento [uri] criado pelo usuário ("Salvar em arquivo"). */
    suspend fun abrirSaida(uri: String): OutputStream

    /** Arquivo novo no cache para compartilhar; apaga exportações anteriores. */
    fun novoArquivoParaCompartilhar(nome: String): File

    /** Uri `content://` que outros apps podem ler, para o [arquivo] criado por [novoArquivoParaCompartilhar]. */
    fun uriParaCompartilhar(arquivo: File): String

    /** Apaga uma cópia feita por [copiarParaCache]. */
    fun descartar(arquivo: ArquivoEscolhido)
}
