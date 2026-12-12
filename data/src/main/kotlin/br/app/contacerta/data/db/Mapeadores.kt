package br.app.contacerta.data.db

import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.OrigemLancamento
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate

// Conversões entre entidades Room e modelos de domínio.

/** Converte a entidade em [Conta]; `tipo` volta a enum e o saldo inicial (centavos) vira [Money]. */
fun ContaEntity.paraDominio(): Conta =
    Conta(id, nome, TipoConta.valueOf(tipo), Money(saldoInicial), cor, icone, arquivada, ordem, diaFechamento, diaVencimento)

/** Converte a entidade em [Grupo], com a faixa da regra 50/30/20 como [FaixaRegra]. */
fun GrupoEntity.paraDominio(): Grupo = Grupo(id, nome, FaixaRegra.valueOf(faixa), arquivado, ordem)

/** Converte a entidade em [Categoria], com o tipo como [TipoCategoria]. */
fun CategoriaEntity.paraDominio(): Categoria = Categoria(id, nome, TipoCategoria.valueOf(tipo), grupoPadraoId, arquivada, ordem)

/** Converte a entidade em [Subcategoria]. */
fun SubcategoriaEntity.paraDominio(): Subcategoria = Subcategoria(id, categoriaId, nome, arquivada)

/**
 * Converte a entidade em [Lancamento]: `data` (epochDay) vira [LocalDate] e os valores em centavos viram [Money].
 * Os campos de sincronização e `descricaoNorm`/`dedupeKey` ficam só na camada de dados.
 */
fun LancamentoEntity.paraDominio(): Lancamento =
    Lancamento(
        id = id,
        data = LocalDate.fromEpochDays(data),
        tipo = TipoLancamento.valueOf(tipo),
        contaId = contaId,
        contaVinculadaId = contaVinculadaId,
        descricao = descricao,
        categoriaId = categoriaId,
        subcategoriaId = subcategoriaId,
        grupoId = grupoId,
        entrada = Money(entrada),
        saida = Money(saida),
        transfEntrada = Money(transfEntrada),
        transfSaida = Money(transfSaida),
        observacao = observacao,
        origem = OrigemLancamento.valueOf(origem),
        importacaoId = importacaoId,
        transferenciaId = transferenciaId,
        ehTransferencia = ehTransferencia,
        repetirDia = repetirDia,
        repetirAte = repetirAte?.let { LocalDate.fromEpochDays(it) },
        forma = forma?.let { f -> FormaTransacao.entries.firstOrNull { it.name == f } },
        modalidade = modalidade?.let { m -> Modalidade.entries.firstOrNull { it.name == m } },
        parcelamentoId = parcelamentoId,
        parcela = parcela,
        parcelas = parcelas,
        serieId = serieId,
    )
