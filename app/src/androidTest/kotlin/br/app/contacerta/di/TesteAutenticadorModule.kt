package br.app.contacerta.di

import android.content.Context
import androidx.fragment.app.FragmentActivity
import br.app.contacerta.seguranca.Autenticador
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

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

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AutenticadorModule::class])
object TesteAutenticadorModule {
    @Provides
    @Singleton
    fun autenticador(): Autenticador = AutenticadorFalso
}
