package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository

private val gerarUuid: () -> String = { novoIdAleatorio() }

/**
 * Salva o formulário (FR-001, FR-001a, FR-002). Transferência vira dois lançamentos ligados pelo mesmo
 * `transferencia_id`: "Transf. Saída" na origem e "Transf. Entrada" no destino. Na edição, os ids são
 * mantidos; se o tipo mudar entre simples e transferência, os registros antigos são excluídos e novos criados.
 */
class SalvarLancamento(
    private val repo: LancamentoRepository,
    private val novoId: () -> String = gerarUuid,
) {
    /** Valida [form] contra [contexto] e grava; [idEditado] identifica o lançamento em edição (nulo = novo). */
    suspend operator fun invoke(
        form: FormularioLancamento,
        contexto: ContextoCadastros,
        idEditado: Id? = null,
        escopo: EscopoParcela = EscopoParcela.SO_ESTA,
    ): ResultadoSalvar {
        val erros = ValidacaoLancamento.validar(form, contexto.contas, contexto.categorias, contexto.subcategorias)
        if (erros.isNotEmpty()) return ResultadoSalvar.Invalido(erros)
        val valor = validado(ValidacaoLancamento.valor(form.valorTexto), CampoLancamento.VALOR)
        val original = idEditado?.let { repo.obter(it) }
        val originais = original?.transferenciaId?.let { repo.obterTransferencia(it) } ?: listOfNotNull(original)
        return try {
            val gravado = gravar(form, valor, contexto, originais, original to escopo)
            val desfazivel = idEditado == null && !form.repetir && !form.criaParcelas
            ResultadoSalvar.Sucesso(gravado.takeIf { desfazivel })
        } catch (e: FalhaDeGravacaoException) {
            ResultadoSalvar.FalhaGravacao(e)
        }
    }

    /** Grava conforme o caso e devolve o id do lançamento principal; [edicao] é o original e o alcance escolhido. */
    private suspend fun gravar(
        form: FormularioLancamento,
        valor: Money,
        contexto: ContextoCadastros,
        originais: List<Lancamento>,
        edicao: Pair<Lancamento?, EscopoParcela>,
    ): Id {
        val (original, escopo) = edicao
        return when {
            form.tipo == TipoLancamento.TRANSFERENCIA -> salvarTransferencia(form, valor, contexto, originais)
            form.criaParcelas -> criarParcelas(form, valor, originais)
            original?.parcelamentoId != null && form.tipo == TipoLancamento.SAIDA -> salvarParcelas(form, valor, original, escopo)
            original?.serieId != null && original.transferenciaId == null ->
                original.id.also { EdicaoDeSerie(repo).salvar(simples(form, valor, original, originais), original, form.repetir, escopo) }
            else -> salvarSimples(form, valor, original, originais)
        }
    }

    private suspend fun salvarSimples(
        form: FormularioLancamento,
        valor: Money,
        original: Lancamento?,
        originais: List<Lancamento>,
    ): Id {
        val eraTransferencia = original?.transferenciaId != null
        // Repetição nova: os meses criados depois ficam ligados a este pelo id da série (spec 021).
        val novo =
            simples(form, valor, original, originais).let {
                if (original == null &&
                    form.repetir
                ) {
                    it.copy(serieId = novoId())
                } else {
                    it
                }
            }
        if (eraTransferencia) repo.substituir(originais.map { it.id }, listOf(novo)) else repo.salvar(novo)
        return novo.id
    }

    /** O lançamento simples descrito pelo formulário, sem parcela. */
    private fun simples(
        form: FormularioLancamento,
        valor: Money,
        original: Lancamento?,
        originais: List<Lancamento>,
    ): Lancamento {
        val base = if (original?.transferenciaId != null) null else original
        return Lancamento(
            id = base?.id ?: novoId(),
            data = validado(form.data, CampoLancamento.DATA),
            tipo = form.tipo,
            contaId = validado(form.contaId, CampoLancamento.CONTA),
            descricao = form.descricao.trim(),
            categoriaId = validado(form.categoriaId, CampoLancamento.CATEGORIA),
            subcategoriaId = form.subcategoriaId,
            grupoId = validado(form.grupoId, CampoLancamento.GRUPO),
            entrada = if (form.tipo == TipoLancamento.ENTRADA) valor else Money.ZERO,
            saida = if (form.tipo == TipoLancamento.SAIDA) valor else Money.ZERO,
            observacao = form.observacao.trim().ifEmpty { null },
            repetirDia = MarcaDeRepeticao.dia(form, originais.firstOrNull()),
            repetirAte = MarcaDeRepeticao.ate(form),
            origem = originais.firstOrNull()?.origem ?: OrigemLancamento.MANUAL,
            importacaoId = originais.firstOrNull()?.importacaoId,
            forma = form.forma,
            modalidade = form.modalidade,
        )
    }

    /** Compra parcelada nova: [valor] é o total, dividido em parcelas mensais a partir da data escolhida. */
    private suspend fun criarParcelas(
        form: FormularioLancamento,
        valor: Money,
        originais: List<Lancamento>,
    ): Id {
        val quantidade = validado(Parcelamento.quantidade(form.parcelasTexto), CampoLancamento.PARCELAS)
        val primeira = simples(form, valor, null, originais).copy(repetirDia = null, repetirAte = null)
        val parcelamentoId = novoId()
        val valores = Parcelamento.dividir(valor, quantidade)
        val parcelas =
            Parcelamento.datas(primeira.data, quantidade).mapIndexed { i, data ->
                primeira.copy(
                    id = if (i == 0) originais.singleOrNull()?.takeIf { it.transferenciaId == null }?.id ?: novoId() else novoId(),
                    data = data,
                    saida = valores[i],
                    parcelamentoId = parcelamentoId,
                    parcela = i + 1,
                    parcelas = quantidade,
                )
            }
        repo.substituir(originais.map { it.id } - parcelas.map { it.id }.toSet(), parcelas)
        return parcelas.first().id
    }

    /** Edição de uma parcela: as do [escopo] recebem os mesmos dados e valor; cada uma mantém a própria data. */
    private suspend fun salvarParcelas(
        form: FormularioLancamento,
        valor: Money,
        original: Lancamento,
        escopo: EscopoParcela,
    ): Id {
        val editada = simples(form, valor, original, listOf(original)).copy(repetirDia = null, repetirAte = null)
        val alvos =
            Parcelamento.alvos(
                repo.obterParcelamento(validado(original.parcelamentoId, CampoLancamento.PARCELAS)),
                original,
                escopo,
            )
        val gravar =
            alvos.map { p ->
                if (p.id == original.id) {
                    editada.copy(parcelamentoId = p.parcelamentoId, parcela = p.parcela, parcelas = p.parcelas, modalidade = p.modalidade)
                } else {
                    editada.copy(
                        id = p.id,
                        data = p.data,
                        parcelamentoId = p.parcelamentoId,
                        parcela = p.parcela,
                        parcelas = p.parcelas,
                        modalidade = p.modalidade,
                    )
                }
            }
        repo.substituir(emptyList(), gravar)
        return original.id
    }

    private suspend fun salvarTransferencia(
        form: FormularioLancamento,
        valor: Money,
        contexto: ContextoCadastros,
        originais: List<Lancamento>,
    ): Id {
        val original = originais.singleOrNull()
        if (original != null && original.ehTransferencia && original.transferenciaId == null) {
            salvarTransferenciaAvulsa(form, valor, original)
            return original.id
        }
        val parExistente = originais.size == 2 && originais.all { it.transferenciaId != null }
        val ladoSaidaAntigo = if (parExistente) originais.first { it.transfSaida.isPositive } else null
        val ladoEntradaAntigo = if (parExistente) originais.first { it.id != ladoSaidaAntigo?.id } else null
        val transferenciaId = ladoSaidaAntigo?.transferenciaId ?: novoId()
        val (categoriaSaida, categoriaEntrada) =
            categoriasDosLados(
                validado(form.categoriaId, CampoLancamento.CATEGORIA),
                contexto.categorias,
            )
        val marca = MarcaDeRepeticao.daTransferencia(form, originais, novoId)
        val comum =
            Lancamento(
                id = "",
                data = validado(form.data, CampoLancamento.DATA),
                tipo = TipoLancamento.TRANSFERENCIA,
                contaId = "",
                descricao = form.descricao.trim(),
                categoriaId = "",
                grupoId = validado(form.grupoId, CampoLancamento.GRUPO),
                observacao = form.observacao.trim().ifEmpty { null },
                transferenciaId = transferenciaId,
                ehTransferencia = true,
                repetirDia = marca.first,
                repetirAte = marca.second,
                serieId = marca.third,
                origem = originais.firstOrNull()?.origem ?: OrigemLancamento.MANUAL,
                importacaoId = originais.firstOrNull()?.importacaoId,
                forma = form.forma,
                modalidade = form.modalidade,
            )
        val saida =
            comum.copy(
                id = ladoSaidaAntigo?.id ?: novoId(),
                contaId = validado(form.contaId, CampoLancamento.CONTA),
                contaVinculadaId = form.contaDestinoId,
                categoriaId = categoriaSaida,
                transfSaida = valor,
            )
        val entrada =
            comum.copy(
                id = ladoEntradaAntigo?.id ?: novoId(),
                contaId = validado(form.contaDestinoId, CampoLancamento.CONTA_DESTINO),
                contaVinculadaId = form.contaId,
                categoriaId = categoriaEntrada,
                transfEntrada = valor,
            )
        if (!parExistente && originais.isNotEmpty()) {
            repo.substituir(originais.map { it.id }, listOf(saida, entrada))
        } else {
            repo.salvarTransferencia(saida, entrada)
        }
        return saida.id
    }

    /**
     * Transferência de linha única (importada da planilha, ou marcada pela categoria): é editada no próprio
     * registro, sem virar par. O valor continua na mesma coluna; se a linha é de recebimento, a conta dela é
     * o destino do formulário e a conta vinculada é a origem.
     */
    private suspend fun salvarTransferenciaAvulsa(
        form: FormularioLancamento,
        valor: Money,
        o: Lancamento,
    ) {
        val recebe = (o.transfEntrada + o.entrada).isPositive
        val conta = validado(if (recebe) form.contaDestinoId else form.contaId, CampoLancamento.CONTA)
        val vinculada = if (recebe) form.contaId else form.contaDestinoId
        repo.salvar(
            o.copy(
                data = validado(form.data, CampoLancamento.DATA),
                contaId = conta,
                contaVinculadaId = vinculada,
                descricao = form.descricao.trim(),
                categoriaId = validado(form.categoriaId, CampoLancamento.CATEGORIA),
                subcategoriaId = null,
                grupoId = validado(form.grupoId, CampoLancamento.GRUPO),
                observacao = form.observacao.trim().ifEmpty { null },
                repetirDia = MarcaDeRepeticao.dia(form, o),
                repetirAte = MarcaDeRepeticao.ate(form),
                entrada = if (o.entrada.isPositive) valor else Money.ZERO,
                saida = if (o.saida.isPositive) valor else Money.ZERO,
                transfEntrada = if (o.transfEntrada.isPositive) valor else Money.ZERO,
                transfSaida = if (o.transfSaida.isPositive) valor else Money.ZERO,
                forma = form.forma,
                modalidade = form.modalidade,
            ),
        )
    }

    private fun <T : Any> validado(
        valor: T?,
        campo: CampoLancamento,
    ): T = requireNotNull(valor) { "Campo $campo vazio: esperado preenchido, porque o formulário já passou pela validação" }

    /**
     * Se a categoria escolhida for "TRANSF ENTRADA" ou "TRANSF SAIDA", cada lado recebe a sua (padrão da
     * planilha); com outra categoria de transferência, os dois lados usam a escolhida.
     */
    private fun categoriasDosLados(
        escolhida: Id,
        categorias: List<Categoria>,
    ): Pair<Id, Id> {
        val porNome = categorias.filter { !it.arquivada }.associateBy { it.nomeNorm }
        val saida = porNome[NOME_TRANSF_SAIDA]
        val entrada = porNome[NOME_TRANSF_ENTRADA]
        val ehPadrao = escolhida == saida?.id || escolhida == entrada?.id
        return if (ehPadrao && saida != null && entrada != null) saida.id to entrada.id else escolhida to escolhida
    }

    private companion object {
        val NOME_TRANSF_SAIDA = TextoNormalizado.normalizar("TRANSF SAIDA")
        val NOME_TRANSF_ENTRADA = TextoNormalizado.normalizar("TRANSF ENTRADA")
    }
}
