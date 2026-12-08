package br.app.contacerta.testutil

/** Arquivos do aparelho em pastas temporárias. */
class ArquivosFake(
    private val pasta: java.io.File = kotlin.io.path.createTempDirectory("arquivos").toFile(),
) : br.app.contacerta.arquivos.ArquivosDoAparelho {
    /** Conteúdo do arquivo "escolhido" no seletor, por uri. */
    val documentos = mutableMapOf<String, Pair<String, ByteArray>>()

    /** Documentos criados pelo "Salvar em arquivo", por uri. */
    val salvos = mutableMapOf<String, java.io.ByteArrayOutputStream>()
    var descartados = 0

    override suspend fun copiarParaCache(uri: String): br.app.contacerta.arquivos.ArquivoEscolhido {
        val (nome, bytes) = documentos[uri] ?: throw java.io.FileNotFoundException(uri)
        val f = java.io.File.createTempFile("imp", ".tmp", pasta).apply { writeBytes(bytes) }
        return br.app.contacerta.arquivos.ArquivoEscolhido(f, nome)
    }

    override suspend fun abrirSaida(uri: String): java.io.OutputStream = java.io.ByteArrayOutputStream().also { salvos[uri] = it }

    override fun novoArquivoParaCompartilhar(nome: String): java.io.File = java.io.File(pasta, nome)

    override fun uriParaCompartilhar(arquivo: java.io.File): String = "content://teste/${arquivo.name}"

    override fun descartar(arquivo: br.app.contacerta.arquivos.ArquivoEscolhido) {
        descartados++
        arquivo.arquivo.delete()
    }
}
