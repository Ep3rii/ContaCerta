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

    @Test
    fun migra_de_2_para_3_com_tabelas_de_sincronizacao() {
        helper.createDatabase(NOME_3, 2).use { v2 ->
            v2.execSQL(
                "INSERT INTO importacoes (id, nome_arquivo, iniciada_em, modo, abas_lidas, abas_ignoradas, importados, duplicados, " +
                    "sem_data, sem_valor, contas_criadas, categorias_criadas, subcategorias_criadas, grupos_criados, desfeita) " +
                    "VALUES ('i', 'a.csv', 1, 'ACRESCENTAR', '[]', '[]', 0, 0, 0, 0, '[]', '[]', '[]', '[]', 0)",
            )
        }
        helper.runMigrationsAndValidate(NOME_3, 3, true).use { v3 ->
            v3.query("SELECT COUNT(*) FROM importacoes").use { c ->
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
            }
            v3.execSQL("INSERT INTO sync_cursor (tabela, ultima_revision) VALUES ('grupos', 10)")
            v3.execSQL("INSERT INTO sync_log (instante, resultado, codigo_erro) VALUES (1, 'SUCESSO', NULL)")
        }
    }

    @Test
    fun migra_de_3_para_4_mantendo_lancamentos_sem_repeticao() {
        helper.createDatabase(NOME_4, 3).use { v3 ->
            v3.execSQL(
                "INSERT INTO lancamentos (id, data, tipo, conta_id, descricao, descricao_norm, categoria_id, grupo_id, entrada, saida, " +
                    "transf_entrada, transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id, dirty) " +
                    "VALUES ('l', 20522, 'SAIDA', 'c', 'Mercado', 'mercado', 'cat', 'g', 0, 4873, 0, 0, 'MANUAL', 0, 'k', 1, 1, 'd', 1)",
            )
        }
        helper.runMigrationsAndValidate(NOME_4, 4, true).use { v4 ->
            v4.query("SELECT saida, repetir_dia FROM lancamentos WHERE id = 'l'").use { c ->
                c.moveToFirst()
                assertEquals(4873L, c.getLong(0))
                assertEquals(true, c.isNull(1))
            }
        }
    }

    @Test
    fun migra_de_4_para_5_sem_forma_nem_parcela() {
        helper.createDatabase(NOME_5, 4).use { v4 ->
            v4.execSQL(
                "INSERT INTO lancamentos (id, data, tipo, conta_id, descricao, descricao_norm, categoria_id, grupo_id, entrada, saida, " +
                    "transf_entrada, transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id, dirty, " +
                    "repetir_dia) " +
                    "VALUES ('l', 20522, 'SAIDA', 'c', 'Mercado', 'mercado', 'cat', 'g', 0, 4873, 0, 0, 'MANUAL', 0, 'k', 1, 1, 'd', 1, 10)",
            )
        }
        helper.runMigrationsAndValidate(NOME_5, 5, true).use { v5 ->
            v5.query("SELECT saida, repetir_dia, forma, parcela FROM lancamentos WHERE id = 'l'").use { c ->
                c.moveToFirst()
                assertEquals(4873L, c.getLong(0))
                assertEquals(10, c.getInt(1))
                assertEquals(true, c.isNull(2) && c.isNull(3))
            }
        }
    }

    @Test
    fun migra_de_5_para_6_mantendo_as_metas_sem_nomes() {
        helper.createDatabase(NOME_6, 5).use { v5 ->
            v5.execSQL(
                "INSERT INTO config_usuario (id, meta_necessidades_pct, meta_desejos_pct, meta_futuro_pct, created_at, updated_at, " +
                    "device_id, dirty) VALUES (1, 60, 20, 20, 1, 1, 'd', 1)",
            )
        }
        helper.runMigrationsAndValidate(NOME_6, 6, true).use { v6 ->
            v6.query("SELECT meta_necessidades_pct, nome_necessidades, nome_desejos, nome_futuro FROM config_usuario").use { c ->
                c.moveToFirst()
                assertEquals(60, c.getInt(0))
                assertEquals(true, c.isNull(1) && c.isNull(2) && c.isNull(3))
            }
        }
    }

    @Test
    fun migra_de_6_para_7_mantendo_a_repeticao_sem_prazo() {
        helper.createDatabase(NOME_7, 6).use { v6 ->
            v6.execSQL(
                "INSERT INTO lancamentos (id, data, tipo, conta_id, descricao, descricao_norm, categoria_id, grupo_id, entrada, saida, " +
                    "transf_entrada, transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id, dirty, " +
                    "repetir_dia) " +
                    "VALUES ('l', 20522, 'ENTRADA', 'c', 'Salário', 'salario', 'cat', 'g', 300000, 0, 0, 0, 'MANUAL', 0, 'k', 1, 1, 'd', 1, 5)",
            )
        }
        helper.runMigrationsAndValidate(NOME_7, 7, true).use { v7 ->
            v7.query("SELECT entrada, repetir_dia, repetir_ate FROM lancamentos WHERE id = 'l'").use { c ->
                c.moveToFirst()
                assertEquals(300000L, c.getLong(0))
                assertEquals(5, c.getInt(1))
                assertEquals(true, c.isNull(2))
            }
        }
    }

    @Test
    fun migra_de_7_para_8_mantendo_a_repeticao_sem_serie() {
        helper.createDatabase(NOME_8, 7).use { v7 ->
            v7.execSQL(
                "INSERT INTO lancamentos (id, data, tipo, conta_id, descricao, descricao_norm, categoria_id, grupo_id, entrada, saida, " +
                    "transf_entrada, transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id, dirty, " +
                    "repetir_dia, repetir_ate) " +
                    "VALUES ('l', 20522, 'SAIDA', 'c', 'Aluguel', 'aluguel', 'cat', 'g', 0, 150000, 0, 0, 'MANUAL', 0, 'k', 1, 1, " +
                    "'d', 1, " +
                    "10, 20700)",
            )
        }
        helper.runMigrationsAndValidate(NOME_8, 8, true).use { v8 ->
            v8.query("SELECT saida, repetir_dia, repetir_ate, serie_id FROM lancamentos WHERE id = 'l'").use { c ->
                c.moveToFirst()
                assertEquals(150000L, c.getLong(0))
                assertEquals(10, c.getInt(1))
                assertEquals(20700, c.getInt(2))
                assertEquals(true, c.isNull(3))
            }
        }
    }

    private companion object {
        const val NOME_8 = "migracao-teste-8.db"
        const val NOME_7 = "migracao-teste-7.db"
        const val NOME_6 = "migracao-teste-6.db"
        const val NOME_4 = "migracao-teste-4.db"
        const val NOME_5 = "migracao-teste-5.db"
        const val NOME = "migracao-teste.db"
        const val NOME_3 = "migracao-teste-3.db"
    }
}
