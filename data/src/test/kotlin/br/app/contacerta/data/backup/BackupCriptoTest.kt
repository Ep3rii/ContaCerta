package br.app.contacerta.data.backup

import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/** T148 — PBKDF2 (600k) + AES-256-GCM; senha errada ou arquivo alterado falham sem devolver dados. */
class BackupCriptoTest {
    private val dados = "{\"lancamentos\":[]}".toByteArray()

    @Test
    fun `ida e volta com 600 mil iteracoes e parametros aleatorios`() {
        val (cifrado, p) = BackupCripto.cifrar(dados, "senha-forte".toCharArray())
        assertEquals(600_000, p.iteracoes)
        assertEquals(16, p.salt.size)
        assertEquals(12, p.nonce.size)
        assertEquals(dados.size + 16, cifrado.size, "texto + tag de 128 bits")
        assertFalse(cifrado.decodeToString().contains("lancamentos"))
        assertContentEquals(dados, BackupCripto.decifrar(cifrado, "senha-forte".toCharArray(), p))

        val (outro, p2) = BackupCripto.cifrar(dados, "senha-forte".toCharArray())
        assertFalse(p.salt.contentEquals(p2.salt) || outro.contentEquals(cifrado), "salt e nonce novos a cada backup")
    }

    @Test
    fun `senha errada falha`() {
        val (cifrado, p) = BackupCripto.cifrar(dados, "senha-certa".toCharArray(), iteracoes = 1_000)
        assertFailsWith<SenhaIncorretaException> { BackupCripto.decifrar(cifrado, "senha-errada".toCharArray(), p) }
    }

    @Test
    fun `arquivo alterado falha`() {
        val (cifrado, p) = BackupCripto.cifrar(dados, "senha-certa".toCharArray(), iteracoes = 1_000)
        cifrado[0] = (cifrado[0].toInt() xor 1).toByte()
        assertFailsWith<SenhaIncorretaException> { BackupCripto.decifrar(cifrado, "senha-certa".toCharArray(), p) }
    }
}
