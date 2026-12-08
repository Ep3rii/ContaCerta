package br.app.contacerta.di

import android.content.Context
import androidx.fragment.app.FragmentActivity
import br.app.contacerta.seguranca.Autenticador

/** Autenticador falso: sem diálogo do sistema; [aprovar] decide o resultado e [pedidos] conta as chamadas. */
object AutenticadorFalso : Autenticador {
    @Volatile var aprovar = true

    @Volatile var pedidos = 0

    override fun disponivel(contexto: Context) = true

    override fun autenticar(
        activity: FragmentActivity,
        aoConcluir: (Boolean) -> Unit,
    ) {
        pedidos++
        aoConcluir(aprovar)
    }
}
