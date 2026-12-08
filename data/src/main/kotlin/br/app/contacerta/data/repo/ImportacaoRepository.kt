package br.app.contacerta.data.repo

import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.model.Id
import kotlinx.coroutines.flow.Flow
import java.io.File

/** Importação de planilhas (US4, FR-022–FR-023a). */
interface ImportacaoRepository {
    /** `true` se já existem lançamentos (o app pergunta "acrescentar" ou "substituir tudo" — US4-5). */
    suspend fun temLancamentos(): Boolean

    /**
     * Lê o [arquivo] e monta o plano (regras I1–I4) sem gravar nada. [aoProgredir] recebe as linhas lidas.
     * Cancelar a corrotina interrompe a leitura. @throws br.app.contacerta.data.files.ArquivoIlegivelException
     */
    suspend fun analisar(
        arquivo: File,
        nomeArquivo: String,
        modo: ModoImportacao,
        aoProgredir: (Int) -> Unit = {},
    ): PlanoImportacao

    /** Grava o [plano] em uma única transação (regra I4). @throws FalhaDeGravacaoException se falhar; nada muda. */
    suspend fun aplicar(plano: PlanoImportacao)

    /** A importação mais recente, se houver. */
    fun observarUltima(): Flow<ImportacaoRegistrada?>

    /**
     * Desfaz a importação [id] se for a última, no modo acrescentar e ainda não desfeita (FR-023a): exclui os
     * lançamentos dela (inclusive editados) e os cadastros que ela criou e que ficaram sem uso. As exclusões são
     * marcadas para sincronizar. Retorna `false` se não era possível desfazer.
     */
    suspend fun desfazer(id: Id): Boolean
}
