package br.app.contacerta.data.backup

import java.io.IOException

/** O backup é protegido e a senha não foi informada. */
class SenhaNecessariaException : IOException("Backup protegido por senha")
