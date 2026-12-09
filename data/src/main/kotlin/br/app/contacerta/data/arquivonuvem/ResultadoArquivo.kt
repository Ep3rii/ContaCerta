package br.app.contacerta.data.arquivonuvem

/** Resultado de criar ou atualizar o arquivo de sincronização. */
sealed interface ResultadoArquivo {
    /** Gravado e conferido. */
    data class Ok(
        val vinculo: VinculoNuvem,
    ) : ResultadoArquivo

    /** O serviço não mantém o acesso ao arquivo: escolher outro. */
    data object AcessoNaoMantido : ResultadoArquivo

    /** A senha não abre o arquivo; nada mudou. */
    data object SenhaIncorreta : ResultadoArquivo

    /** O arquivo não é de sincronização do ContaCerta, está danificado ou é de uma versão mais nova; nada mudou. */
    data object NaoReconhecido : ResultadoArquivo

    /** O arquivo não foi encontrado ou o acesso a ele foi retirado; nada mudou. */
    data object SemAcesso : ResultadoArquivo

    /** O arquivo apagaria muitos lançamentos deste aparelho; nada mudou, e a pessoa decide. */
    data class ExclusaoEmMassa(
        val quantidade: Int,
    ) : ResultadoArquivo

    /** Os dados do arquivo já estão no aparelho, mas não foi possível gravar o resultado de volta. */
    data class GravacaoPendente(
        val vinculo: VinculoNuvem,
    ) : ResultadoArquivo

    /** Não foi possível ler, gravar ou conferir o arquivo. */
    data object Falha : ResultadoArquivo
}
