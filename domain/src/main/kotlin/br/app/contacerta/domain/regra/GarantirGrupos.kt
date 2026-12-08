package br.app.contacerta.domain.regra

import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.NomeDuplicadoException
import kotlinx.coroutines.flow.first

/** Cria os [GrupoInterno] que faltam: quem começou com o app vazio não tem nenhum. */
class GarantirGrupos(
    private val cadastros: CadastroRepository,
) {
    /** Devolve todos os grupos, já com os criados agora. */
    suspend operator fun invoke(): List<Grupo> {
        GrupoInterno.faltantes(cadastros.observarGrupos().first(), ::novoIdAleatorio).forEach { salvar(it) }
        return cadastros.observarGrupos().first()
    }

    private suspend fun salvar(grupo: Grupo) {
        try {
            cadastros.salvarGrupo(grupo)
        } catch (_: NomeDuplicadoException) {
            // Outra tela ou a sincronização criou o mesmo grupo neste instante: serve o que já existe.
        }
    }
}
