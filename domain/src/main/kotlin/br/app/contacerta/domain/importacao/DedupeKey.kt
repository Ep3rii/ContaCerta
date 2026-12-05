package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import java.security.MessageDigest

/**
 * Chave de duplicidade (regra I3, data-model.md `Lançamento.dedupe_key`): data + nome normalizado da conta
 * + descrição normalizada + os quatro valores, resumidos em SHA-256 (64 caracteres hexadecimais).
 */
object DedupeKey {
    /**
     * Gera a chave: [data] entra como epochDay, [nomeConta] e [descricao] normalizados por [TextoNormalizado] e os
     * valores em centavos, unidos pelo separador U+001F antes do hash. Retorna o SHA-256 em hexadecimal minúsculo.
     */
    fun gerar(
        data: LocalDate,
        nomeConta: String,
        descricao: String,
        entrada: Money,
        saida: Money,
        transfEntrada: Money,
        transfSaida: Money,
    ): String {
        val bruto =
            listOf(
                data.toEpochDays().toString(),
                TextoNormalizado.normalizar(nomeConta),
                TextoNormalizado.normalizar(descricao),
                entrada.cents.toString(),
                saida.cents.toString(),
                transfEntrada.cents.toString(),
                transfSaida.cents.toString(),
            ).joinToString("\u001f")
        return MessageDigest
            .getInstance("SHA-256")
            .digest(bruto.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
