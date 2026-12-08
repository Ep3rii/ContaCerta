package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import java.io.Closeable

/**
 * Planilha aberta para leitura. As linhas de cada aba são lidas sob demanda (memória constante no .xlsx e no
 * .csv). Fechar o arquivo libera tudo, mesmo que alguma aba não tenha sido lida até o fim.
 */
interface ArquivoPlanilha : Closeable {
    /** Abas na ordem do arquivo. Um .csv tem uma aba, com o nome do arquivo sem a extensão. */
    val abas: List<AbaPlanilha>
}
