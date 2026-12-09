# Privacidade: verificação de que nenhum dado financeiro sai do app

[← Documentação](../README.md)

Registro da tarefa T169 (FR-036), feita em 2026-12-06 sobre a versão 0.3.0 + acabamento. Repita esta
verificação a cada dependência nova e antes de cada release.

> **Regra (FR-036):** descrições, valores, nomes de contas e e-mail nunca vão para serviços de terceiros.
> O app não tem conta, servidor nem permissão de internet desde 2026-12-08, quando o Supabase foi removido.

## 1. Para onde o app se conecta

| Destino | Quando | O que trafega |
| --- | --- | --- |
| Serviço de arquivos escolhido por você (Drive, OneDrive, Dropbox…) | Só com a sincronização por arquivo ligada | Todos os dados, cifrados no aparelho com a sua senha; o envio é feito pelo app do serviço |
| Seletor de arquivos e compartilhamento do Android | Só quando você importa, exporta ou salva um backup | O arquivo que você escolheu, para o destino que você escolheu |

Como foi conferido:
- no código do app (`rg '"https?://' */src/main`), as únicas URLs são os namespaces XML do escritor de .xlsx;
- o manifesto remove a permissão `INTERNET`, mesmo que uma biblioteca a peça: o Android impede qualquer conexão. O
  manifesto final do APK também herda das bibliotecas permissões que **não dão acesso a dados nem à
  internet**:
  - `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` e `FOREGROUND_SERVICE`, do WorkManager, para a sincronização
    em segundo plano;
  - `USE_BIOMETRIC` e `USE_FINGERPRINT`, do androidx.biometric, para o bloqueio do app;
  - `br.app.contacerta.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, do core-ktx, uma permissão interna do
    próprio app.

## 2. Dependências

Lista conferida com `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`.

- **Nenhum SDK de análise, anúncios, relatório de falhas ou rastreamento** (Firebase, Crashlytics,
  Sentry, AppCenter etc.).
- **Nenhuma biblioteca acessa a rede.** Todas só trabalham no aparelho (Room, SQLCipher, Apache POI, DataStore, WorkManager,
  Biometric).
- **log4j-api** e **slf4j-api** (do Apache POI) são só interfaces; sem uma implementação no app, não
  registram nada.

## 3. Logs

- **Release:** `ReleaseLogTree` registra só avisos e erros e **descarta a mensagem**. Grava apenas a tag
  e o tipo da exceção (ex.: `evento registrado (IOException)`), porque uma mensagem poderia conter
  descrição, valor, nome de conta ou e-mail.
- **Mensagens de log do código:** todas são textos fixos ou citam só nomes de tabela e códigos técnicos.
  Conferido com `rg 'Timber\.'`.
- **`SyncLog`:** guarda só o resultado e um código técnico (ex.: `sem_rede`, `HTTP_500`), nunca conteúdo
  do usuário.

## 4. Dados guardados no aparelho

| Dado | Proteção |
| --- | --- |
| Banco (lançamentos, cadastros, metas) | SQLCipher com chave de 256 bits guardada cifrada pelo Android Keystore |
| Acesso ao arquivo de sincronização | Arquivo cifrado (AES-GCM, Keystore) fora do backup do Android; a senha não é guardada |
| Preferências do aparelho | DataStore; não contêm dados financeiros |
| Backup do Android | Desativado (`allowBackup="false"`); o backup do app é o arquivo `.contacerta`, opcionalmente cifrado com senha |
| Tela de apps recentes | Miniatura protegida (`setRecentsScreenshotEnabled(false)` / `FLAG_SECURE`) |

## Resultado

Nenhum caminho envia dados financeiros a terceiros. A única saída é a que a pessoa escolhe: o arquivo de sincronização
(cifrado), um backup ou uma planilha exportada.
