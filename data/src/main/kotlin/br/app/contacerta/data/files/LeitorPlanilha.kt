package br.app.contacerta.data.files

import java.io.File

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
