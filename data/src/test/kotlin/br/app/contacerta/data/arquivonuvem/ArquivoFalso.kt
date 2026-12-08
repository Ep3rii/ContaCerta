package br.app.contacerta.data.arquivonuvem

import java.io.IOException

/** Arquivo num serviço falso; as opções simulam os problemas dos serviços reais. */
class ArquivoFalso : ArquivoRemoto {
    var conteudo = ByteArray(0)
    var mantemAcesso = true
    var falhaAoGravar = false
    var estragar = false
    val acessos = mutableSetOf<String>()

    override suspend fun manterAcesso(uri: String) {
        if (!mantemAcesso) throw AcessoNaoMantidoException()
        acessos += uri
    }

    override suspend fun soltarAcesso(uri: String) {
        acessos -= uri
    }

    override suspend fun descrever(uri: String) = DescricaoArquivo("sync.contacerta", "Google Drive")

    override suspend fun ler(uri: String) = conteudo

    override suspend fun gravar(
        uri: String,
        dados: ByteArray,
    ) {
        if (falhaAoGravar) throw IOException("sem espaço")
        conteudo = if (estragar) dados.copyOf(dados.size / 2) else dados
    }
}
