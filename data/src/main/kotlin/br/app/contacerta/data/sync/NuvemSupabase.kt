package br.app.contacerta.data.sync

import br.app.contacerta.data.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Cliente Supabase (Auth + Postgrest + Functions sobre Ktor OkHttp) criado só no primeiro uso e só se
 * [ConfigNuvem.ativa]. A sessão é persistida por [sessao] (`SessaoCifrada`) e renovada automaticamente.
 */
class NuvemSupabase(
    private val config: ConfigNuvem,
    private val sessao: SessionManager,
) {
    /** `null` quando o build não tem nuvem configurada. */
    val cliente: SupabaseClient? by lazy {
        if (!config.ativa) {
            null
        } else {
            createSupabaseClient(config.url, config.chaveAnon) {
                httpEngine = OkHttp.create()
                // FR-036: no release o SDK não registra nada (requisições e erros podem citar dados do usuário).
                defaultLogLevel = if (BuildConfig.DEBUG) LogLevel.WARNING else LogLevel.NONE
                install(Auth) {
                    sessionManager = sessao
                    // OTP e ID token não usam PKCE: nada além da sessão cifrada é gravado no aparelho.
                    codeVerifierCache = MemoryCodeVerifierCache()
                    alwaysAutoRefresh = true
                    autoLoadFromStorage = true
                    autoSaveToStorage = true
                }
                install(Postgrest)
                install(Functions)
            }
        }
    }
}
