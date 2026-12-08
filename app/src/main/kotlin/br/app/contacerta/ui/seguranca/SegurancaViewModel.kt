package br.app.contacerta.ui.seguranca

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.arquivos.ArquivosDoAparelho
import br.app.contacerta.data.backup.BackupInvalidoException
import br.app.contacerta.data.backup.BackupLido
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ModoRestauracao
import br.app.contacerta.data.backup.MotivoBackupInvalido
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.backup.SenhaIncorretaException
import br.app.contacerta.data.backup.SenhaNecessariaException
import br.app.contacerta.data.repo.ApagarDadosLocais
import br.app.contacerta.di.Agora
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.domain.repo.PreferenciasRepository
import br.app.contacerta.seguranca.Autenticador
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

/** Mensagens curtas da tela (snackbar). */
enum class AvisoSeguranca { BACKUP_SALVO, BACKUP_ERRO }

/** Etapas da restauração (contracts/backup-format.md › Restauração). */
sealed interface EtapaRestauracao {
    /** Nada em andamento. */
    data object Nenhuma : EtapaRestauracao

    /** Lendo ou gravando. */
    data object Processando : EtapaRestauracao

    /** Backup protegido: pedir a senha ([senhaIncorreta] depois de uma tentativa errada). */
    data class PedirSenha(
        val senhaIncorreta: Boolean = false,
    ) : EtapaRestauracao

    /** O app já tem dados: escolher substituir ou mesclar. */
    data class EscolherModo(
        val lancamentos: Int,
    ) : EtapaRestauracao

    /** Segunda confirmação de "substituir tudo". */
    data object ConfirmarSubstituir : EtapaRestauracao

    /** Concluída. */
    data class Concluida(
        val gravados: Int,
        val ignorados: Int,
    ) : EtapaRestauracao

    /** Recusada; nada foi alterado. */
    data class Erro(
        val motivo: MotivoBackupInvalido?,
    ) : EtapaRestauracao
}

/** Escolha do diálogo "Gerar backup": com [senha], ou `null` para "Sem senha". */
private class ProtecaoBackup(
    val senha: String?,
)

/** Segurança e backup (T162, US8). */
@HiltViewModel
class SegurancaViewModel
    @Inject
    constructor(
        private val preferencias: PreferenciasRepository,
        private val writer: BackupWriter,
        private val restaurar: RestaurarBackup,
        private val apagarDadosLocais: ApagarDadosLocais,
        private val arquivos: ArquivosDoAparelho,
        private val agora: Agora,
        private val autenticador: Autenticador,
    ) : ViewModel() {
        /** `true` se o aparelho tem biometria ou bloqueio de tela para o bloqueio do app. */
        fun autenticacaoDisponivel(contexto: Context): Boolean = autenticador.disponivel(contexto)

        val prefs: StateFlow<Preferencias?> = preferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val _restauracao = MutableStateFlow<EtapaRestauracao>(EtapaRestauracao.Nenhuma)
        val restauracao: StateFlow<EtapaRestauracao> = _restauracao.asStateFlow()

        private val _gerando = MutableStateFlow(false)
        val gerando: StateFlow<Boolean> = _gerando.asStateFlow()

        private val _aviso = MutableStateFlow<AvisoSeguranca?>(null)
        val aviso: StateFlow<AvisoSeguranca?> = _aviso.asStateFlow()

        private var arquivo: String? = null
        private var lido: BackupLido? = null

        fun alterarBloqueio(ativo: Boolean) = atualizar { it.copy(bloqueioAtivo = ativo) }

        fun alterarTempo(segundos: Int) = atualizar { it.copy(tempoBloqueioS = segundos) }

        fun alterarOcultar(ocultar: Boolean) = atualizar { it.copy(ocultarValores = ocultar) }

        private fun atualizar(t: (Preferencias) -> Preferencias) {
            viewModelScope.launch { preferencias.atualizar(t) }
        }

        /** Nome sugerido: `contacerta-backup-AAAAMMDD-HHMM.contacerta`. */
        fun nomeSugerido(): String {
            val d = agora.dataHora()
            return "contacerta-backup-%04d%02d%02d-%02d%02d.contacerta".format(d.year, d.month.ordinal + 1, d.day, d.hour, d.minute)
        }

        /** Proteção escolhida para o próximo backup; `null` quando não há escolha pendente. */
        private var protecao: ProtecaoBackup? = null

        /**
         * Guarda a escolha enquanto o seletor de arquivos está aberto. Fica aqui, e não na tela, para não se
         * perder quando o aparelho é girado: sem ela, um backup com senha sairia sem proteção.
         */
        fun prepararBackup(senha: String?) {
            protecao = ProtecaoBackup(senha)
        }

        /** Grava o backup no documento [uri] escolhido pelo usuário, com a proteção de [prepararBackup]. */
        fun gerarBackup(uri: String) {
            val escolhida = protecao
            protecao = null
            if (escolhida == null) {
                // O sistema encerrou o app com o seletor aberto: melhor falhar do que gravar sem a senha.
                _aviso.value = AvisoSeguranca.BACKUP_ERRO
                return
            }
            viewModelScope.launch {
                _gerando.value = true
                _aviso.value =
                    try {
                        arquivos.abrirSaida(uri).use { writer.gerar(it, escolhida.senha?.toCharArray()) }
                        AvisoSeguranca.BACKUP_SALVO
                    } catch (e: IOException) {
                        Timber.w(e, "Falha ao gravar o backup")
                        AvisoSeguranca.BACKUP_ERRO
                    } finally {
                        _gerando.value = false
                    }
            }
        }

        fun avisoExibido() {
            _aviso.value = null
        }

        /** Abre o arquivo escolhido e segue para a senha, a escolha do modo ou a gravação. */
        fun abrirBackup(uri: String) {
            arquivo = uri
            ler(null)
        }

        fun informarSenha(senha: String) = ler(senha)

        private fun ler(senha: String?) {
            val uri = arquivo ?: return
            viewModelScope.launch {
                _restauracao.value = EtapaRestauracao.Processando
                _restauracao.value =
                    try {
                        val copia = arquivos.copiarParaCache(uri)
                        val backup =
                            try {
                                withContext(Dispatchers.IO) { copia.arquivo.inputStream().use { restaurar.ler(it, senha?.toCharArray()) } }
                            } finally {
                                arquivos.descartar(copia)
                            }
                        lido = backup
                        if (restaurar.temDados()) {
                            EtapaRestauracao.EscolherModo(backup.conteudo.lancamentos.count { it.deletedAt == null })
                        } else {
                            aplicarAgora(ModoRestauracao.SUBSTITUIR)
                        }
                    } catch (e: SenhaNecessariaException) {
                        Timber.i(e, "Backup protegido")
                        EtapaRestauracao.PedirSenha()
                    } catch (e: SenhaIncorretaException) {
                        Timber.i(e, "Senha do backup incorreta")
                        EtapaRestauracao.PedirSenha(senhaIncorreta = true)
                    } catch (e: BackupInvalidoException) {
                        Timber.w(e, "Backup recusado")
                        EtapaRestauracao.Erro(e.motivo)
                    } catch (e: IOException) {
                        Timber.w(e, "Falha ao ler o backup")
                        EtapaRestauracao.Erro(null)
                    }
            }
        }

        /** "Mesclar" ou primeiro passo de "Substituir tudo". */
        fun escolherModo(modo: ModoRestauracao) {
            if (modo == ModoRestauracao.SUBSTITUIR) {
                _restauracao.value = EtapaRestauracao.ConfirmarSubstituir
            } else {
                aplicar(modo)
            }
        }

        /** Segunda confirmação de "Substituir tudo". */
        fun confirmarSubstituir() = aplicar(ModoRestauracao.SUBSTITUIR)

        private fun aplicar(modo: ModoRestauracao) {
            viewModelScope.launch {
                _restauracao.value = EtapaRestauracao.Processando
                _restauracao.value = aplicarAgora(modo)
            }
        }

        private suspend fun aplicarAgora(modo: ModoRestauracao): EtapaRestauracao {
            val backup = lido ?: return EtapaRestauracao.Nenhuma
            val r = restaurar.aplicar(backup.conteudo, modo)
            lido = null
            // Restaurar em instalação limpa conclui a primeira abertura.
            preferencias.atualizar { it.copy(primeiraAberturaConcluida = true) }
            return EtapaRestauracao.Concluida(r.lancamentosGravados, r.lancamentosIgnorados)
        }

        fun fecharRestauracao() {
            lido = null
            arquivo = null
            _restauracao.update { EtapaRestauracao.Nenhuma }
        }

        /** Apaga todos os dados deste aparelho (depois da dupla confirmação); o app volta à primeira abertura. */
        fun apagarDados() {
            viewModelScope.launch { apagarDadosLocais.apagar() }
        }
    }
