package br.app.contacerta.data.arquivonuvem

/** Arquivo num serviço da pessoa, escolhido no seletor do Android. Toda falha chega como `IOException`. */
interface ArquivoRemoto {
    /** Pede acesso permanente de leitura e gravação. @throws AcessoNaoMantidoException se o serviço não oferecer. */
    suspend fun manterAcesso(uri: String)

    /** Devolve o acesso permanente; não falha se ele já não existir. */
    suspend fun soltarAcesso(uri: String)

    /** Nome do arquivo e do serviço. */
    suspend fun descrever(uri: String): DescricaoArquivo

    /** Instante da última alteração informado pelo serviço, ou `null` se ele não informar. Não baixa o arquivo. */
    suspend fun versao(uri: String): Long?

    /** Apaga o arquivo do serviço. */
    suspend fun apagar(uri: String)

    /** Conteúdo completo. @throws ArquivoInacessivelException se ele não existir mais ou o acesso tiver sido retirado. */
    suspend fun ler(uri: String): ByteArray

    /** Substitui todo o conteúdo. */
    suspend fun gravar(
        uri: String,
        dados: ByteArray,
    )
}
