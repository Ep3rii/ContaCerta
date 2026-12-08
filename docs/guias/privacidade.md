# Privacidade: verificação de que nenhum dado financeiro sai do app

Registro da tarefa T169 (FR-036), feita em 2026-12-06 sobre a versão 0.3.0 + acabamento. Repita esta
verificação a cada dependência nova e antes de cada release.

> **Regra (FR-036):** descrições, valores, nomes de contas e e-mail nunca vão para serviços de terceiros.
> Com conta ativa, os dados vão só para o projeto Supabase do app, com acesso restrito a cada usuário
> (Row Level Security).

## 1. Para onde o app se conecta

| Destino | Quando | O que trafega |
| --- | --- | --- |
| Supabase do app (Auth, Postgrest, Functions) | Só com conta ativa ou durante o login | E-mail e código no login; registros sincronizados do próprio usuário; pedido de exclusão da conta |
| Google (Credential Manager) | Só ao tocar em "Entrar com Google" (desativado sem `GOOGLE_WEB_CLIENT_ID`) | Pedido de credencial com o nonce; nenhum dado financeiro |
| Serviço de arquivos escolhido por você (Drive, OneDrive, Dropbox…) | Só com a sincronização por arquivo ligada | Todos os dados, cifrados no aparelho com a sua senha; o envio é feito pelo app do serviço |
| Seletor de arquivos e compartilhamento do Android | Só quando você importa, exporta ou salva um backup | O arquivo que você escolheu, para o destino que você escolheu |

Como foi conferido:
- no código do app (`rg '"https?://' */src/main`), as únicas URLs são os namespaces XML do escritor
  de .xlsx (fora de `src/main` só aparecem endereços do Supabase local e de teste, que não entram no APK);
- todo acesso à rede passa por `NuvemSupabase` (Ktor + OkHttp);
- de rede, o app pede só `INTERNET` e `ACCESS_NETWORK_STATE` (`app/src/main/AndroidManifest.xml`). O
  manifesto final do APK também herda das bibliotecas permissões que **não dão acesso a dados nem à
  rede**:
  - `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` e `FOREGROUND_SERVICE`, do WorkManager, para a sincronização
    em segundo plano;
  - `USE_BIOMETRIC` e `USE_FINGERPRINT`, do androidx.biometric, para o bloqueio do app;
  - `br.app.contacerta.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, do core-ktx, uma permissão interna do
    próprio app.
- no release, o tráfego é só por TLS (`network_security_config`). O build debug aceita HTTP apenas para o
  Supabase local (`10.0.2.2` e `localhost`).

## 2. Dependências

Lista conferida com `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`.

- **Nenhum SDK de análise, anúncios, relatório de falhas ou rastreamento** (Firebase, Crashlytics,
  Sentry, AppCenter etc.).
- **Bibliotecas que acessam a rede:** só `supabase-kt` (com Ktor e OkHttp) e o Google Play Services do
  Credential Manager, usado apenas no login com Google.
- **Demais bibliotecas:** só trabalham no aparelho (Room, SQLCipher, Apache POI, DataStore, WorkManager,
  Biometric).
- **multiplatform-settings** (do supabase-kt) não guarda nada: a sessão fica no `SessaoCifrada`, cifrada
  com o Keystore, e o verificador PKCE fica só em memória (`MemoryCodeVerifierCache`).
- **log4j-api** e **slf4j-api** (do Apache POI) são só interfaces; sem uma implementação no app, não
  registram nada.

## 3. Logs

- **Release:** `ReleaseLogTree` registra só avisos e erros e **descarta a mensagem**. Grava apenas a tag
  e o tipo da exceção (ex.: `evento registrado (IOException)`), porque uma mensagem poderia conter
  descrição, valor, nome de conta ou e-mail.
- **SDK do Supabase:** com `LogLevel.NONE` no release, não registra requisições nem erros
  (`NuvemSupabase`).
- **Mensagens de log do código:** todas são textos fixos ou citam só nomes de tabela e códigos técnicos.
  Conferido com `rg 'Timber\.'`.
- **`SyncLog`:** guarda só o resultado e um código técnico (ex.: `sem_rede`, `HTTP_500`), nunca conteúdo
  do usuário.

## 4. Dados guardados no aparelho

| Dado | Proteção |
| --- | --- |
| Banco (lançamentos, cadastros, metas) | SQLCipher com chave de 256 bits guardada cifrada pelo Android Keystore |
| Acesso ao arquivo de sincronização | Arquivo cifrado (AES-GCM, Keystore) fora do backup do Android; a senha não é guardada |
| Sessão da nuvem | Arquivo cifrado (AES-GCM, Keystore) fora do backup do Android |
| Preferências do aparelho | DataStore; não contêm dados financeiros |
| Backup do Android | Desativado (`allowBackup="false"`); o backup do app é o arquivo `.contacerta`, opcionalmente cifrado com senha |
| Tela de apps recentes | Miniatura protegida (`setRecentsScreenshotEnabled(false)` / `FLAG_SECURE`) |

## 5. Nuvem

- **Políticas RLS** em todas as tabelas: cada usuário só lê e grava o que tem o próprio `user_id`.
  Testes pgTAP em `supabase/tests/`.
- **Exclusão de conta:** a Edge Function `delete-account` apaga o usuário e todas as linhas dele. No log,
  registra só o id truncado.

## Resultado

Nenhum caminho envia dados financeiros a terceiros. Ajuste feito nesta verificação: o log do SDK do
Supabase foi desligado no release.
