package br.app.contacerta.testenuvem

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var teste: Teste
    private lateinit var saida: TextView
    private val botoes = mutableListOf<Button>()
    private val relogio = Handler(Looper.getMainLooper())
    private val atualizar =
        object : Runnable {
            override fun run() {
                saida.text = teste.relatorio.ifEmpty { "Toque no botão 1 e escolha o serviço." }
                relogio.postDelayed(this, 1_000)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        teste = Teste(applicationContext)
        saida = TextView(this).apply { setTextIsSelectable(true); textSize = 14f; setPadding(0, 24, 0, 0) }
        val coluna = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
        coluna.botao("1. Criar arquivo e testar") {
            startActivityForResult(
                Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TITLE, "contacerta-teste.txt"),
                CRIAR,
            )
        }
        coluna.botao("2. Esperar a versão do computador") { if (teste.uri != null) trabalhar { teste.esperarComputador() } }
        coluna.botao("3. Copiar relatório") {
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("relatório", teste.relatorio))
            Toast.makeText(this, "Relatório copiado", Toast.LENGTH_SHORT).show()
        }
        coluna.addView(saida)
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(coluna) })
    }

    private fun LinearLayout.botao(texto: String, acao: () -> Unit) =
        addView(Button(context).apply { text = texto; isAllCaps = false; setOnClickListener { acao() } }.also { botoes += it })

    private fun trabalhar(acao: () -> Unit) {
        botoes.take(2).forEach { it.isEnabled = false }
        thread {
            acao()
            runOnUiThread { botoes.forEach { it.isEnabled = true } }
        }
    }

    override fun onResume() {
        super.onResume()
        relogio.post(atualizar)
    }

    override fun onPause() {
        relogio.removeCallbacks(atualizar)
        super.onPause()
    }

    @Deprecated("API simples basta para o protótipo")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (requestCode == CRIAR && resultCode == RESULT_OK && uri != null) trabalhar { teste.iniciar(uri) }
    }

    private companion object {
        const val CRIAR = 1
    }
}
