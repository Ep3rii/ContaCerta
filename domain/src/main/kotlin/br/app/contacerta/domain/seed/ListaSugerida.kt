package br.app.contacerta.domain.seed

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.novoIdAleatorio

/**
 * Lista sugerida do documento de referência (FR-015, FR-017).
 *
 * Grupo padrão: o protótipo e a spec não definem um grupo por categoria, então só os casos inequívocos
 * recebem grupo padrão (ex.: Receitas → Receita, Moradia → Necessidades, Lazer → Desejos); as demais
 * categorias ficam sem grupo padrão e o usuário escolhe no lançamento.
 */
object ListaSugerida {
    private val contas =
        listOf(
            "Banco do Brasil" to TipoConta.CORRENTE,
            "Itaú" to TipoConta.CORRENTE,
            "CEF 1" to TipoConta.CORRENTE,
            "CEF 2" to TipoConta.POUPANCA,
            "Sicredi" to TipoConta.CORRENTE,
            "Inter" to TipoConta.CORRENTE,
            "Nubank" to TipoConta.CORRENTE,
            "Mercado Pago" to TipoConta.CARTEIRA,
            "Honda" to TipoConta.CARTAO_OUTROS,
            "C6 Bank" to TipoConta.CORRENTE,
        )

    private val grupos =
        listOf(
            "Futuro financeiro" to FaixaRegra.FUTURO,
            "Transferência" to FaixaRegra.NENHUMA,
            "Necessidades" to FaixaRegra.NECESSIDADES,
            "Receita" to FaixaRegra.NENHUMA,
            "A classificar" to FaixaRegra.NENHUMA,
            "Desejos" to FaixaRegra.DESEJOS,
            "Patrimonial" to FaixaRegra.NENHUMA,
            "Dívida" to FaixaRegra.NECESSIDADES,
            "Reembolso" to FaixaRegra.NENHUMA,
        )

    /** (nome, tipo, grupo padrão ou null). */
    private val categorias =
        listOf(
            Triple("Poupança e Investimentos", TipoCategoria.AMBOS, "Futuro financeiro"),
            Triple("Receitas", TipoCategoria.RECEITA, "Receita"),
            Triple("TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA, "Transferência"),
            Triple("TRANSF SAIDA", TipoCategoria.TRANSFERENCIA, "Transferência"),
            Triple("Alimentação", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Dívidas e Ônus Reais", TipoCategoria.DESPESA, "Dívida"),
            Triple("Não Classificado", TipoCategoria.AMBOS, "A classificar"),
            Triple("Saúde", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Transporte", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Compras Pessoais", TipoCategoria.DESPESA, "Desejos"),
            Triple("Despesas Gerais", TipoCategoria.DESPESA, null),
            Triple("Pagamentos a Terceiros", TipoCategoria.AMBOS, null),
            Triple("Contas Essenciais", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Cartão de Crédito", TipoCategoria.DESPESA, null),
            Triple("Despesas Bancárias", TipoCategoria.DESPESA, null),
            Triple("Lazer e Bem-estar", TipoCategoria.DESPESA, "Desejos"),
            Triple("Moradia", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Impostos e Taxas", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Doações e Ajuda Familiar", TipoCategoria.AMBOS, null),
            Triple("Educação", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Reembolsos", TipoCategoria.RECEITA, "Reembolso"),
            Triple("Saques", TipoCategoria.AMBOS, null),
        )

    /** Paleta acessível usada nas contas sugeridas (ARGB). */
    private val cores =
        listOf(
            0xFF1565C0,
            0xFFEF6C00,
            0xFF2E7D32,
            0xFF00838F,
            0xFF558B2F,
            0xFFE65100,
            0xFF6A1B9A,
            0xFF0277BD,
            0xFFC62828,
            0xFF37474F,
        ).map { it.toInt() }

    /** Gera os cadastros com IDs novos (cada aparelho gera os seus; a mescla por nome unifica — FR-030a). */
    fun gerar(novoId: () -> String = { novoIdAleatorio() }): CadastrosSugeridos {
        val gruposGerados =
            grupos.mapIndexed { i, (nome, faixa) -> Grupo(id = novoId(), nome = nome, faixa = faixa, ordem = i) }
        val grupoPorNome = gruposGerados.associateBy { it.nome }
        return CadastrosSugeridos(
            contas =
                contas.mapIndexed { i, (nome, tipo) ->
                    Conta(
                        id = novoId(),
                        nome = nome,
                        tipo = tipo,
                        cor = cores[i % cores.size],
                        icone = iconePara(tipo),
                        ordem = i,
                    )
                },
            grupos = gruposGerados,
            categorias =
                categorias.mapIndexed { i, (nome, tipo, grupo) ->
                    Categoria(
                        id = novoId(),
                        nome = nome,
                        tipo = tipo,
                        grupoPadraoId =
                            grupo?.let {
                                grupoPorNome.getValue(it).id
                            },
                        ordem = i,
                    )
                },
        )
    }

    /**
     * Faixa da regra 50/30/20 de um grupo pelo nome (ex.: "Dívida" → Necessidades), comparando sem acentos e
     * maiúsculas. Nomes fora da lista sugerida ficam fora da regra ([FaixaRegra.NENHUMA]). Usado ao criar grupos
     * na importação (regra I2).
     */
    fun faixaDoGrupo(nome: String): FaixaRegra {
        val chave = TextoNormalizado.normalizar(nome)
        return grupos.firstOrNull { (n, _) -> TextoNormalizado.normalizar(n) == chave }?.second ?: FaixaRegra.NENHUMA
    }

    /** `true` se [nome] é um dos grupos sugeridos, cuja faixa na regra já é conhecida. */
    fun conheceGrupo(nome: String): Boolean {
        val chave = TextoNormalizado.normalizar(nome)
        return grupos.any { (n, _) -> TextoNormalizado.normalizar(n) == chave }
    }

    /** Cor da paleta das contas sugeridas para a conta de posição [indice] (repete após o fim da paleta). */
    fun cor(indice: Int): Int = cores[Math.floorMod(indice, cores.size)]

    /** Ícone padrão por tipo de conta. */
    fun iconePara(tipo: TipoConta): String =
        when (tipo) {
            TipoConta.CORRENTE -> "banco"
            TipoConta.POUPANCA -> "poupanca"
            TipoConta.INVESTIMENTO -> "investimento"
            TipoConta.CARTEIRA -> "carteira"
            TipoConta.CARTAO_OUTROS, TipoConta.CARTAO_CREDITO -> "cartao"
        }
}
