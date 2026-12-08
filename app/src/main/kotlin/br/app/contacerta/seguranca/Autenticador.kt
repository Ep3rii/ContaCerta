package br.app.contacerta.seguranca

import android.content.Context
import androidx.fragment.app.FragmentActivity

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
