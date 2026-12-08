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
    /** Última gravação confirmada (epoch ms). */
    val ultimaGravacao: Long,
)
