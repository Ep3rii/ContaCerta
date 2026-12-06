package br.app.contacerta.seguranca

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import br.app.contacerta.R
import javax.inject.Inject

/** Autenticação do usuário pelo sistema; os testes de UI usam uma implementação falsa. */
interface Autenticador {
    /** `true` se o aparelho tem biometria ou bloqueio de tela configurado. */
    fun disponivel(contexto: Context): Boolean

    /** Mostra o diálogo do sistema e informa se o usuário foi autenticado. */
    fun autenticar(
        activity: FragmentActivity,
        aoConcluir: (Boolean) -> Unit,
    )
}

/**
 * [Autenticador] com `BiometricPrompt` (ADR 0004): biometria forte ou credencial do aparelho na API 30+;
 * nas APIs 26–29, biometria fraca ou credencial (a combinação forte + credencial não existe nelas).
 */
class AutenticadorBiometrico
    @Inject
    constructor() : Autenticador {
        private val autenticadores =
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.R
            ) {
                BIOMETRIC_STRONG or DEVICE_CREDENTIAL
            } else {
                BIOMETRIC_WEAK or DEVICE_CREDENTIAL
            }

        override fun disponivel(contexto: Context): Boolean =
            BiometricManager.from(contexto).canAuthenticate(autenticadores) == BiometricManager.BIOMETRIC_SUCCESS

        override fun autenticar(
            activity: FragmentActivity,
            aoConcluir: (Boolean) -> Unit,
        ) {
            val prompt =
                BiometricPrompt(
                    activity,
                    ContextCompat.getMainExecutor(activity),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = aoConcluir(true)

                        override fun onAuthenticationError(
                            errorCode: Int,
                            errString: CharSequence,
                        ) = aoConcluir(false)
                    },
                )
            val info =
                BiometricPrompt.PromptInfo
                    .Builder()
                    .setTitle(activity.getString(R.string.bloqueio_prompt_titulo))
                    .setSubtitle(activity.getString(R.string.bloqueio_prompt_subtitulo))
                    .setAllowedAuthenticators(autenticadores)
                    .build()
            prompt.authenticate(info)
        }
    }
