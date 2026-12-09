package br.app.contacerta.data.arquivonuvem

/** Problema a registrar no vínculo depois de sincronizar; `null` se deu certo. */
internal fun ResultadoArquivo.erroDoVinculo(): ErroVinculo? =
    when (this) {
        is ResultadoArquivo.Ok -> null
        is ResultadoArquivo.GravacaoPendente, ResultadoArquivo.Falha -> ErroVinculo.FALHA
        ResultadoArquivo.SemAcesso, ResultadoArquivo.AcessoNaoMantido -> ErroVinculo.SEM_ACESSO
        ResultadoArquivo.SenhaIncorreta -> ErroVinculo.SENHA
        ResultadoArquivo.NaoReconhecido -> ErroVinculo.NAO_RECONHECIDO
        is ResultadoArquivo.ExclusaoEmMassa -> ErroVinculo.EXCLUSAO_EM_MASSA
    }
