package br.app.contacerta.data.arquivonuvem

import java.io.IOException

/** Vínculo em memória (o Android Keystore não existe nos testes de JVM). */
class VinculoEmMemoria : VinculoRepository {
    private var atual: VinculoNuvem? = null

    override suspend fun obter() = atual

    override suspend fun salvar(vinculo: VinculoNuvem) {
        atual = vinculo
    }

    override suspend fun apagar() {
        atual = null
    }
}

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
