package br.app.contacerta.data.arquivonuvem

/** Último problema da sincronização. [FALHA] é passageira: o app tenta de novo sozinho. As outras pedem uma ação. */
enum class ErroVinculo { FALHA, SEM_ACESSO, NAO_RECONHECIDO, SENHA, EXCLUSAO_EM_MASSA }
