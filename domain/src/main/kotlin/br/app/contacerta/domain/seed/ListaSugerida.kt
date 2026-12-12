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
 * Lista sugerida da primeira abertura (spec 008): os 10 bancos mais usados no Brasil e 5 categorias de saída e 5 de
 * entrada. As saídas cobrem as três faixas da regra 50/30/20, para que a regra já funcione sem cadastrar nada.
 * As categorias internas de transferência entram junto, sem aparecer na lista de categorias.
 */
object ListaSugerida {
    /**
     * Os 10 bancos, como (nome, cor ARGB): a cor lembra a do banco, para reconhecer a conta de relance. Na primeira
     * abertura, a pessoa escolhe quais usa (spec 016).
     */
    val bancos: List<Pair<String, Int>> =
        listOf(
            "Nubank" to 0xFF820AD1,
            "Itaú" to 0xFFEC7000,
            "Bradesco" to 0xFFCC092F,
            "Banco do Brasil" to 0xFF465EFF,
            "Caixa" to 0xFF005CA9,
            "Santander" to 0xFFEC0000,
            "Inter" to 0xFFFF7A00,
            "C6 Bank" to 0xFF242424,
            "Mercado Pago" to 0xFF00A1E4,
            "PicPay" to 0xFF11C76F,
        ).map { (nome, cor) -> nome to cor.toInt() }

    /** Conta de dinheiro vivo, oferecida junto com os bancos na primeira abertura (spec 017, E1); só entra se marcada. */
    const val CARTEIRA = "Carteira"
    private const val COR_CARTEIRA = 0xFF2E7D32

    /** Tudo o que a primeira abertura oferece para marcar: os 10 bancos e a carteira. */
    val opcoesDeConta: List<Pair<String, Int>> get() = bancos + (CARTEIRA to COR_CARTEIRA.toInt())

    /**
     * Grupos que o app conhece pelo nome, com a faixa na regra. Servem também à importação (regra I2), que reconhece
     * os grupos da planilha de referência.
     */
    private val gruposConhecidos =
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

    /** Grupos criados na primeira abertura: só os que as categorias sugeridas usam. */
    private val gruposCriados = listOf("Necessidades", "Desejos", "Futuro financeiro", "Receita", "Transferência")

    /** (nome, tipo, grupo padrão). */
    private val categorias =
        listOf(
            Triple("Moradia", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Alimentação", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Transporte", TipoCategoria.DESPESA, "Necessidades"),
            Triple("Lazer", TipoCategoria.DESPESA, "Desejos"),
            Triple("Investimentos", TipoCategoria.DESPESA, "Futuro financeiro"),
            Triple("Salário", TipoCategoria.RECEITA, "Receita"),
            Triple("Renda extra", TipoCategoria.RECEITA, "Receita"),
            Triple("Rendimentos", TipoCategoria.RECEITA, "Receita"),
            Triple("Vendas", TipoCategoria.RECEITA, "Receita"),
            Triple("Reembolsos", TipoCategoria.RECEITA, "Receita"),
            Triple("TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA, "Transferência"),
            Triple("TRANSF SAIDA", TipoCategoria.TRANSFERENCIA, "Transferência"),
        )

    /** Paleta acessível para contas novas (ARGB). */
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

    /**
     * Gera os cadastros com IDs novos (cada aparelho gera os seus; a mescla por nome unifica — FR-030a). Com [bancos], só
     * as contas com esses nomes (bancos e, se marcada, a carteira) são criadas; sem, os 10 bancos.
     */
    fun gerar(
        novoId: () -> String = { novoIdAleatorio() },
        bancos: Set<String>? = null,
    ): CadastrosSugeridos {
        val gruposGerados =
            gruposCriados.mapIndexed { i, nome -> Grupo(id = novoId(), nome = nome, faixa = faixaDoGrupo(nome), ordem = i) }
        val grupoPorNome = gruposGerados.associateBy { it.nome }
        return CadastrosSugeridos(
            contas =
                (if (bancos == null) this.bancos else opcoesDeConta.filter { (nome, _) -> nome in bancos }).mapIndexed { i, (nome, cor) ->
                    val tipo = if (nome == CARTEIRA) TipoConta.CARTEIRA else TipoConta.CORRENTE
                    Conta(id = novoId(), nome = nome, tipo = tipo, cor = cor, icone = iconePara(tipo), ordem = i)
                },
            grupos = gruposGerados,
            categorias =
                categorias.mapIndexed { i, (nome, tipo, grupo) ->
                    Categoria(
                        id = novoId(),
                        nome = nome,
                        tipo = tipo,
                        grupoPadraoId = grupoPorNome.getValue(grupo).id,
                        ordem = i,
                    )
                },
        )
    }

    /**
     * Faixa da regra 50/30/20 de um grupo pelo nome (ex.: "Dívida" → Necessidades), comparando sem acentos e
     * maiúsculas. Nomes fora dos grupos conhecidos ficam fora da regra ([FaixaRegra.NENHUMA]). Usado ao criar grupos
     * na importação (regra I2).
     */
    fun faixaDoGrupo(nome: String): FaixaRegra {
        val chave = TextoNormalizado.normalizar(nome)
        return gruposConhecidos.firstOrNull { (n, _) -> TextoNormalizado.normalizar(n) == chave }?.second ?: FaixaRegra.NENHUMA
    }

    /** `true` se [nome] é um dos grupos conhecidos, cuja faixa na regra já é conhecida. */
    fun conheceGrupo(nome: String): Boolean {
        val chave = TextoNormalizado.normalizar(nome)
        return gruposConhecidos.any { (n, _) -> TextoNormalizado.normalizar(n) == chave }
    }

    /** Cor da paleta para a conta de posição [indice] (repete após o fim da paleta). */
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
