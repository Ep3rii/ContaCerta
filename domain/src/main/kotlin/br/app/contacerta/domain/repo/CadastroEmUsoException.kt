package br.app.contacerta.domain.repo

/**
 * O cadastro tem [quantidade] lançamentos e não pode ser excluído sem um destino para eles (FR-016).
 * Alternativa: arquivar, que preserva o histórico.
 */
class CadastroEmUsoException(
    val quantidade: Int,
) : IllegalStateException("Cadastro usado por $quantidade lançamento(s): escolha um destino ou arquive")
