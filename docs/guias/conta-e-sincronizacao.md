# Conta e sincronização

Guia da User Story 7 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md): entrar com uma conta
para guardar os dados na nuvem e usar o mesmo histórico em mais de um aparelho Android. O protocolo
completo está em [contracts/sync-protocol.md](../../specs/001-controle-financas-pessoais/contracts/sync-protocol.md).

## Sem conta

A conta é opcional. Sem ela, tudo funciona e fica guardado só no aparelho, criptografado.

## Entrar

Em **Mais → Conta e sincronização → Entrar**:

1. Digite o e-mail e toque em **Enviar código**. Chega um e-mail com um **código de 6 dígitos**. Não há
   link de login.
2. Digite o código e toque em **Confirmar**. O código vale por 10 minutos. Código errado ou expirado
   mostra uma mensagem; peça outro em **Reenviar código**, que libera depois de 60 segundos.
3. **Entrar com Google** aparece desativado até o projeto ter um client ID do Google configurado
   (`GOOGLE_WEB_CLIENT_ID`).

Sem conexão ou com um erro no login, o app continua funcionando normalmente.

No **primeiro login** de um aparelho, tudo o que já existe nele é enviado. Contas, categorias,
subcategorias e grupos com o mesmo nome em aparelhos diferentes viram um só cadastro (sem diferenciar
maiúsculas, acentos e espaços). Os lançamentos passam a apontar para esse cadastro, sem duplicar nada.
Com a lista sugerida nos dois aparelhos, o resultado é uma única lista.

## O que é sincronizado

Lançamentos, contas, categorias, subcategorias, grupos e as metas da regra 50/30/20. Ficam só no
aparelho: tema, bloqueio, ocultar valores e o período selecionado.

| Quando | O que acontece |
| --- | --- |
| Você grava algo | Envio 5 s depois, se houver rede |
| App aberto | Ciclo completo ao abrir ou voltar ao app; novidades de outros aparelhos são buscadas a cada 30 s |
| Em segundo plano | A cada 15 minutos, com rede |
| **Sincronizar agora** | Na hora |
| Sem rede | Fica pendente e é enviado quando a conexão voltar |

**Conflitos**: se o mesmo lançamento foi alterado em dois aparelhos, vale a alteração mais recente. Uma
exclusão nunca é desfeita por outro aparelho: o registro excluído não volta.

## Estado da sincronização

A tela **Conta e sincronização** mostra:

- **Sincronizado**: tudo enviado, com a data e a hora da última sincronização;
- **Sincronizando…**: um ciclo está em andamento;
- **Pendente**: há alterações esperando conexão, com a quantidade;
- **Erro**: o último ciclo falhou. **Erro: entre novamente** indica sessão expirada. O uso local
  continua normalmente.

**Últimos erros** lista os erros mais recentes, com data e hora. Para facilitar o suporte, guarda só um
código técnico, nunca descrições, valores ou nomes.

## Sair

**Sair da conta** oferece duas opções:

- **Sair e manter os dados**: os dados continuam no aparelho e podem ser usados sem conta. Ao entrar de
  novo, na mesma conta ou em outra, vale a regra de primeiro login.
- **Sair e apagar os dados deste aparelho**: pede confirmação e avisa quantas alterações ainda não foram
  enviadas. Depois apaga o banco local e o app volta à primeira abertura. Os dados na nuvem não são
  apagados.

## Privacidade

- Na nuvem, cada usuário só lê e grava os próprios dados (Row Level Security do Supabase).
- A sessão fica num arquivo cifrado com uma chave do Android Keystore e não entra no backup do Android.
- Todo o tráfego usa TLS. Só o build de desenvolvimento aceita HTTP, e apenas para o Supabase local do
  emulador (`10.0.2.2`).

## Para desenvolvedores

- **Supabase local**: `npx supabase start` sobe o banco com as migrações de `supabase/migrations/`.
  Copie `API_URL` (no emulador, troque `127.0.0.1` por `10.0.2.2`) e `ANON_KEY` de
  `npx supabase status -o env` para `SUPABASE_URL` e `SUPABASE_ANON_KEY` no `local.properties`. Os
  e-mails com o código chegam ao Mailpit, em `http://127.0.0.1:54324`.
- **Regras**: `domain/.../sync/RegrasSync.kt` (LWW com desempate por `device_id`, tombstone definitivo,
  reapontamento da mescla).
- **Motor**: `data/.../sync/SyncEngine.kt` faz o push em lotes de 500, a mescla por nome no conflito
  409/`23505`, o pull por `revision` e a reemissão de tombstones. A rede fica em `RemotoSupabase`
  (Postgrest) e o login em `SupabaseProvedorAuth`, `AuthRepository` e `SessaoCifrada`. Os gatilhos ficam
  em `SyncScheduler` e `SyncWorker`, e o estado da tela em `StatusSync`.
- **Telas**: `app/.../ui/conta/` (`EntrarScreen`, `ContaSincronizacaoScreen` e `LoginGoogle` com o
  Credential Manager).
- **Testes**:
  - JVM: `RegrasSyncTest`, `SyncEngineTest` (remoto em memória), `AuthRepositoryTest`, `StatusSyncTest`
    e `ContaScreenshotTest`;
  - banco: `supabase/tests/rls_e_sync.test.sql`, com `npx supabase test db`;
  - instrumentado: `ContaFluxoTest`, com nuvem falsa (`TesteNuvemModule`);
  - integração: `./gradlew :data:syncIntegrationTest`, com o Supabase local rodando. São 100 ciclos com
    dois aparelhos, edição offline, conflito, exclusão e reconexão, mais a medição de propagação do
    SC-006.
