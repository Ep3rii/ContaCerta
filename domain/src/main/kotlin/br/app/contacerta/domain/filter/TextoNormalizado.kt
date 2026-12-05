package br.app.contacerta.domain.filter

import java.text.Normalizer
import java.util.Locale

/**
 * Normalização de textos para comparação e busca: minúsculas, sem acentos, espaços das pontas removidos e
 * internos colapsados. É a chave de `nome_norm` e `descricao_norm` (data-model.md › Convenções).
 */
object TextoNormalizado {
    private val marcas = Regex("""\p{Mn}+""")
    private val espacos = Regex("""\s+""")

    /** Forma normalizada de [texto] (ex.: "  Café   da Manhã " → "cafe da manha"). */
    fun normalizar(texto: String): String =
        Normalizer
            .normalize(texto, Normalizer.Form.NFD)
            .replace(marcas, "")
            .lowercase(Locale.ROOT)
            .replace(espacos, " ")
            .trim()

    /** `true` se [texto] contém [termo], ignorando maiúsculas e acentos. */
    fun contem(
        texto: String,
        termo: String,
    ): Boolean = normalizar(texto).contains(normalizar(termo))
}
