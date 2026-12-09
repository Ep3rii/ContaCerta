package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Subcategoria

/**
 * Plano completo de uma importação (regra I4): tudo o que será gravado, montado em memória antes de
 * qualquer alteração. Só é aplicado depois que o usuário confirma o [resumo].
 */
data class PlanoImportacao(
    val importacaoId: Id,
    val nomeArquivo: String,
    val modo: ModoImportacao,
    val resumo: ResumoImportacao,
    val novasContas: List<Conta>,
    val novosGrupos: List<Grupo>,
    val novasCategorias: List<Categoria>,
    val novasSubcategorias: List<Subcategoria>,
    val lancamentos: List<Lancamento>,
    /** Linhas que ficaram de fora e podem ser corrigidas na revisão (spec 011). */
    val problemas: List<LinhaComProblema> = emptyList(),
)
