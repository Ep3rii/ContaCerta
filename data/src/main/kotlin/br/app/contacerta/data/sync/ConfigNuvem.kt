package br.app.contacerta.data.sync

/**
 * Endereço e chave pública (anon) do projeto Supabase, lidos de `local.properties` ou de variáveis de
 * ambiente no build. Vazios = build sem nuvem: o app funciona só no aparelho e a tela de conta explica isso.
 */
data class ConfigNuvem(
    val url: String,
    val chaveAnon: String,
    /** Client ID "Web" do Google Cloud; vazio = botão Google desativado. */
    val googleWebClientId: String,
) {
    /** `true` se este build tem um projeto Supabase configurado. */
    val ativa: Boolean get() = url.isNotBlank() && chaveAnon.isNotBlank()
}
