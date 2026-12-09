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
    ): ResultadoSalvar {
        val erros = ValidacaoLancamento.validar(form, contexto.contas, contexto.categorias, contexto.subcategorias)
        if (erros.isNotEmpty()) return ResultadoSalvar.Invalido(erros)
        val valor = validado(ValidacaoLancamento.valor(form.valorTexto), CampoLancamento.VALOR)
        val original = idEditado?.let { repo.obter(it) }
        val originais = original?.transferenciaId?.let { repo.obterTransferencia(it) } ?: listOfNotNull(original)
        return try {
            if (form.tipo == TipoLancamento.TRANSFERENCIA) {
                salvarTransferencia(form, valor, contexto, originais)
            } else {
                salvarSimples(form, valor, original, originais)
            }
            ResultadoSalvar.Sucesso
        } catch (e: FalhaDeGravacaoException) {
            ResultadoSalvar.FalhaGravacao(e)
        }
    }

    private suspend fun salvarSimples(
        form: FormularioLancamento,
        valor: Money,
        original: Lancamento?,
        originais: List<Lancamento>,
    ) {
        val eraTransferencia = original?.transferenciaId != null
        val base = if (eraTransferencia) null else original
        val novo =
            Lancamento(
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
                repetirDia = repetirDia(form, originais.firstOrNull()),
                origem = originais.firstOrNull()?.origem ?: OrigemLancamento.MANUAL,
                importacaoId = originais.firstOrNull()?.importacaoId,
                forma = form.forma,
                modalidade = form.modalidade,
            )
        if (eraTransferencia) repo.substituir(originais.map { it.id }, listOf(novo)) else repo.salvar(novo)
    }

    private suspend fun salvarTransferencia(
        form: FormularioLancamento,
        valor: Money,
        contexto: ContextoCadastros,
        originais: List<Lancamento>,
    ) {
        val original = originais.singleOrNull()
        if (original != null && original.ehTransferencia && original.transferenciaId == null) {
            salvarTransferenciaAvulsa(form, valor, original)
            return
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
                repetirDia = repetirDia(form, originais.firstOrNull()),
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
                repetirDia = repetirDia(form, o),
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

    /** Sem mudar a data, mantém o dia da repetição: em 28/02, quem repete no dia 31 continua no 31. */
    private fun repetirDia(
        form: FormularioLancamento,
        original: Lancamento?,
    ): Int? = if (form.repetir) original?.repetirDia?.takeIf { original.data == form.data } ?: form.data?.day else null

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
