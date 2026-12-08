package br.app.contacerta.ui.cadastros

import androidx.annotation.StringRes
import br.app.contacerta.R

/** Erro de um formulário de cadastro. */
enum class ErroCadastro { NOME_OBRIGATORIO, NOME_LONGO, NOME_DUPLICADO }

/** Mensagem mostrada no campo. */
@StringRes
fun ErroCadastro.mensagem(): Int =
    when (this) {
        ErroCadastro.NOME_OBRIGATORIO -> R.string.erro_obrigatorio
        ErroCadastro.NOME_LONGO -> R.string.erro_texto_longo
        ErroCadastro.NOME_DUPLICADO -> R.string.erro_nome_duplicado
    }
