package br.app.contacerta.data.arquivonuvem

import kotlinx.serialization.Serializable

/**
 * Ligação deste aparelho com o arquivo de sincronização (spec 002). Guarda a chave derivada da senha, nunca a
 * senha, para gravar sem pedi-la de novo. [chaveB64], [saltB64] e [iteracoes] valem para o arquivo inteiro.
 */
@Serializable
data class VinculoNuvem(
    val uri: String,
    val nomeArquivo: String,
    /** Nome do serviço (ex.: "Google Drive"), ou vazio se não for conhecido. */
    val servico: String,
    val chaveB64: String,
    val saltB64: String,
    val iteracoes: Int,
    /** Última sincronização confirmada (epoch ms). */
    val ultimaGravacao: Long,
    /** Alteração do arquivo na última vez em que foi lido ou gravado, segundo o serviço. */
    val versaoConferida: Long? = null,
    /** Os dados do arquivo já estão aqui, mas os deste aparelho ainda não foram gravados nele. */
    val gravacaoPendente: Boolean = false,
    val erro: ErroVinculo? = null,
    /** Quantos lançamentos o arquivo apagaria, com [ErroVinculo.EXCLUSAO_EM_MASSA]. */
    val exclusoes: Int = 0,
    /** Última leitura do arquivo (epoch ms). */
    val lidoEm: Long = 0,
) {
    /** `true` se a pessoa precisa agir ou se faz mais de 7 dias que a sincronização não dá certo (FR-016). */
    fun precisaDeAtencao(agora: Long): Boolean =
        (erro != null && erro != ErroVinculo.FALHA) || (ultimaGravacao > 0 && agora - ultimaGravacao > LIMITE_SEM_SINCRONIZAR_MS)
}

private const val LIMITE_SEM_SINCRONIZAR_MS = 7 * 24 * 60 * 60 * 1_000L
