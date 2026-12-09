package br.app.contacerta.ui.lancamentos

import androidx.paging.PagingData
import androidx.paging.insertSeparators

/** Insere um cabeçalho antes do primeiro lançamento de cada dia. */
internal fun comCabecalhos(itens: PagingData<LinhaLista>): PagingData<LinhaLista> =
    itens.insertSeparators { antes, depois ->
        val dDepois = (depois as? LinhaLista.Item)?.item?.data ?: return@insertSeparators null
        val dAntes = (antes as? LinhaLista.Item)?.item?.data
        if (dAntes != dDepois) LinhaLista.Cabecalho(dDepois) else null
    }
