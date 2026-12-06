package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.seed.ListaSugerida
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.assertEquals

/** Lançamentos da planilha de teste lidos pelo protótipo (scripts/gerar-golden.mjs), com ids = nomes. */
object PrototipoLancamentos {
    /** Categorias da lista sugerida, com id = nome. */
    val categorias: Map<String, Categoria> =
        ListaSugerida.gerar { "id" }.categorias.associate { it.nome to it.copy(id = it.nome) }

    private fun recurso(caminho: String) =
        Json.parseToJsonElement(
            requireNotNull(PrototipoLancamentos::class.java.getResource(caminho)) {
                "recurso $caminho ausente"
            }.readText(),
        ).jsonObject

    /** Lê o JSON e materializa T1 (conferindo com o que o protótipo calculou). */
    fun carregar(): List<Lancamento> =
        recurso("/fixtures/planilha-teste.lancamentos.json")["lancamentos"]!!.jsonArray.mapIndexed { i, e ->
            val o = e.jsonObject

            fun s(k: String) = o[k]!!.jsonPrimitive.content

            fun m(k: String) = Money(o[k]!!.jsonPrimitive.long)
            val nomeCategoria = s("categoria")
            val categoria = categorias[nomeCategoria] ?: Categoria(nomeCategoria, nomeCategoria, TipoCategoria.AMBOS)
            val base =
                Lancamento(
                    id = "l$i",
                    data = LocalDate.parse(s("data")),
                    tipo = TipoLancamento.SAIDA,
                    contaId = s("conta"),
                    descricao = s("descricao"),
                    categoriaId = nomeCategoria,
                    grupoId = s("grupo"),
                    entrada = m("entrada"),
                    saida = m("saida"),
                    transfEntrada = m("transfEntrada"),
                    transfSaida = m("transfSaida"),
                )
            val materializado = TransferenciaRule.materializar(base, categoria)
            assertEquals(o["ehTransferencia"]!!.jsonPrimitive.boolean, materializado.ehTransferencia, "regra T1 na linha $i")
            materializado
        }
}
