package br.app.contacerta.data.arquivonuvem

import br.app.contacerta.data.backup.ChaveBackup
import java.util.Base64
import javax.crypto.spec.SecretKeySpec

/** Chave guardada no vínculo, pronta para cifrar. */
internal fun VinculoNuvem.chave(): ChaveBackup {
    val b64 = Base64.getDecoder()
    return ChaveBackup(SecretKeySpec(b64.decode(chaveB64), "AES"), b64.decode(saltB64), iteracoes)
}

/** O mesmo vínculo, protegido por outra [chave]. */
internal fun VinculoNuvem.com(chave: ChaveBackup): VinculoNuvem {
    val b64 = Base64.getEncoder()
    return copy(chaveB64 = b64.encodeToString(chave.chave.encoded), saltB64 = b64.encodeToString(chave.salt), iteracoes = chave.iteracoes)
}
