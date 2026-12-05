package br.app.contacerta.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** T100 — migração do banco 1 → 2 (tabela `importacoes`) preserva os dados existentes. */
@RunWith(AndroidJUnit4::class)
class MigracaoTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), ContaCertaDatabase::class.java)

    @Test
    fun migra_de_1_para_2_mantendo_lancamentos() {
        helper.createDatabase(NOME, 1).use { v1 ->
            v1.execSQL(
                "INSERT INTO contas (id, nome, nome_norm, tipo, saldo_inicial, cor, icone, arquivada, ordem, " +
                    "created_at, updated_at, device_id, dirty) " +
                    "VALUES ('c', 'Nubank', 'nubank', 'CORRENTE', 0, 0, 'banco', 0, 0, 1, 1, 'd', 1)",
            )
            v1.execSQL(
                "INSERT INTO lancamentos (id, data, tipo, conta_id, descricao, descricao_norm, categoria_id, grupo_id, entrada, saida, " +
                    "transf_entrada, transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id, dirty) " +
                    "VALUES ('l', 20522, 'SAIDA', 'c', 'Mercado', 'mercado', 'cat', 'g', 0, 4873, 0, 0, 'MANUAL', 0, 'k', 1, 1, 'd', 1)",
            )
        }
        helper.runMigrationsAndValidate(NOME, 2, true).use { v2 ->
            v2.query("SELECT saida FROM lancamentos WHERE id = 'l'").use { c ->
                c.moveToFirst()
                assertEquals(4873L, c.getLong(0))
            }
            v2.query("SELECT COUNT(*) FROM importacoes").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        }
    }

    private companion object {
        const val NOME = "migracao-teste.db"
    }
}
