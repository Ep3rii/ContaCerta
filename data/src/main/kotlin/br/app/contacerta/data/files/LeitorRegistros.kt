package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.Celula
import java.io.BufferedReader

/** Lê um registro CSV por vez (RFC 4180), aceitando CRLF, LF ou CR como fim de linha. */
internal class LeitorRegistros(
    private val r: BufferedReader,
    private val separador: Char,
) {
    private val campos = mutableListOf<String>()
    private val campo = StringBuilder()
    private var emAspas = false
    private var temConteudo = false
    private var fim = false

    /** Próximo registro, ou `null` no fim do arquivo. */
    fun proximo(): List<Celula>? {
        if (fim) return null
        var lido = r.read()
        while (lido >= 0) {
            if (consumir(lido.toChar())) return registro()
            lido = r.read()
        }
        fim = true
        return if (temConteudo || campos.isNotEmpty()) registro() else null
    }

    /** Trata um caractere; devolve `true` quando ele encerra o registro. */
    private fun consumir(ch: Char): Boolean {
        if (emAspas) {
            dentroDeAspas(ch)
            return false
        }
        return when (ch) {
            '"' -> {
                emAspas = true
                temConteudo = true
                false
            }
            separador -> {
                fecharCampo()
                temConteudo = true
                false
            }
            '\r' -> {
                r.mark(1)
                if (r.read() != '\n'.code) r.reset()
                true
            }
            '\n' -> true
            else -> {
                campo.append(ch)
                temConteudo = true
                false
            }
        }
    }

    private fun dentroDeAspas(ch: Char) {
        if (ch != '"') {
            campo.append(ch)
            return
        }
        r.mark(1)
        if (r.read() == '"'.code) {
            campo.append('"')
        } else {
            emAspas = false
            r.reset()
        }
    }

    private fun fecharCampo() {
        campos += campo.toString()
        campo.setLength(0)
    }

    private fun registro(): List<Celula> {
        fecharCampo()
        val linha = campos.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }
        campos.clear()
        temConteudo = false
        return linha
    }
}
