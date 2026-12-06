package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import java.io.Closeable
import java.io.File
import java.io.IOException

/** O arquivo não pôde ser lido como planilha (corrompido, protegido por senha ou de outro formato) — US4-8. */
class ArquivoIlegivelException(
    mensagem: String,
    causa: Throwable? = null,
) : IOException(mensagem, causa)

/**
 * Planilha aberta para leitura. As linhas de cada aba são lidas sob demanda (memória constante no .xlsx e no
 * .csv). Fechar o arquivo libera tudo, mesmo que alguma aba não tenha sido lida até o fim.
 */
interface ArquivoPlanilha : Closeable {
    /** Abas na ordem do arquivo. Um .csv tem uma aba, com o nome do arquivo sem a extensão. */
    val abas: List<AbaPlanilha>
}

/** Escolhe o leitor pelo conteúdo do arquivo (assinatura) e, na dúvida, pela extensão (research R4). */
object LeitorPlanilha {
    /** "PK\u0003\u0004": início de um ZIP (.xlsx). */
    private val assinaturaZip = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    /** Início de um documento OLE2 (.xls do Excel 97–2003). */
    private val assinaturaOle2 = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte())
    private val TAMANHO_ASSINATURA = assinaturaZip.size

    /**
     * Abre o [arquivo] (cópia local do que o usuário escolheu). [nomeOriginal] dá a extensão e o nome da aba
     * de um .csv. @throws ArquivoIlegivelException se não for uma planilha .xlsx, .xls ou .csv legível.
     */
    fun abrir(
        arquivo: File,
        nomeOriginal: String,
    ): ArquivoPlanilha {
        val inicio = ByteArray(TAMANHO_ASSINATURA)
        val lidos = arquivo.inputStream().use { it.read(inicio) }
        val extensao = nomeOriginal.substringAfterLast('.', "").lowercase()
        return when {
            lidos == TAMANHO_ASSINATURA && inicio.contentEquals(assinaturaZip) -> XlsxReader.abrir(arquivo)
            lidos == TAMANHO_ASSINATURA && inicio.contentEquals(assinaturaOle2) -> XlsReader.abrir(arquivo)
            extensao == "xlsx" || extensao == "xls" -> throw ArquivoIlegivelException("O arquivo não é uma planilha do Excel válida.")
            else -> CsvReader.abrir(arquivo, nomeOriginal.substringBeforeLast('.').ifBlank { nomeOriginal })
        }
    }
}
