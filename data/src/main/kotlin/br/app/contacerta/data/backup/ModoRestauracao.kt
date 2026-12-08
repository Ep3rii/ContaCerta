package br.app.contacerta.data.backup

/** Como aplicar um backup quando o app já tem dados (FR-025a). */
enum class ModoRestauracao {
    /** O banco passa a ser igual ao backup; o que não está nele vira exclusão sincronizável. */
    SUBSTITUIR,

    /** Acrescenta lançamentos ausentes (sem duplicados) e mescla cadastros pelo nome (U1). */
    MESCLAR,
}
