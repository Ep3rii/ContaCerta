package br.app.contacerta.data.sync

/** Indicador de sincronização exibido ao usuário (FR-031). */
sealed interface IndicadorSync {
    /** Um ciclo está rodando. */
    data object Sincronizando : IndicadorSync

    /** Tudo enviado; [ultimoSucesso] é o instante (epoch ms) do último ciclo completo, se houver. */
    data class Sincronizado(
        val ultimoSucesso: Long?,
    ) : IndicadorSync

    /** Há alterações locais esperando rede (ou o próximo ciclo). */
    data class Pendente(
        val quantidade: Int,
        val ultimoSucesso: Long?,
    ) : IndicadorSync

    /** O último ciclo falhou por [codigo]; [sessaoExpirada] pede novo login. */
    data class Erro(
        val codigo: String,
        val sessaoExpirada: Boolean,
        val ultimoSucesso: Long?,
    ) : IndicadorSync
}
