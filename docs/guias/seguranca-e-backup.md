# Segurança, backup e controle dos dados

Guia da User Story 8 da [spec 001](../../specs/001-controle-financas-pessoais/spec.md). O formato do
backup está em [contracts/backup-format.md](../../specs/001-controle-financas-pessoais/contracts/backup-format.md)
e as decisões de criptografia no [ADR 0004](../adr/0004-criptografia-e-backup.md).

Tudo fica em **Mais → Segurança e backup**, exceto "Excluir minha conta", que fica em **Conta e
sincronização**.

## Bloqueio do app

- **Bloquear o app** exige a biometria ou o bloqueio de tela do aparelho (PIN, padrão ou senha). A opção
  só pode ser ligada se o aparelho tiver um desses configurado.
- **Bloquear após** define quanto tempo o app pode ficar em segundo plano antes de pedir de novo:
  imediatamente, 30 segundos, **1 minuto (padrão)**, 5 minutos ou 15 minutos.
- Abrir o app do zero **sempre** pede o desbloqueio quando a opção está ligada.
- Enquanto bloqueado, nenhum dado aparece na tela. Depois de desbloquear, você volta para a tela onde
  estava.

## Ocultar valores e apps recentes

- **Ocultar valores** troca todos os valores em reais por `R$ ••••`, inclusive nos textos dos alertas.
  Toque em um valor para revelá-lo.
- A miniatura do ContaCerta na tela de apps recentes nunca mostra o conteúdo. No Android 8 a 12, isso
  também bloqueia capturas de tela do app.

## Backup completo

**Gerar backup completo** salva um arquivo `.contacerta` com todos os lançamentos, contas, categorias,
subcategorias, grupos e metas, inclusive os registros excluídos. Esses registros servem para que uma
restauração não traga de volta o que já tinha sido apagado. Sessão, e-mail, preferências do aparelho e
histórico de importações não entram no arquivo.

| Opção | O que acontece |
| --- | --- |
| **Proteger com senha** (recomendado) | Senha de pelo menos 8 caracteres, digitada duas vezes. Os dados são cifrados com AES-256-GCM e a chave vem da senha (PBKDF2, 600.000 iterações). **A senha não pode ser recuperada.** |
| **Sem senha** | O app avisa que o arquivo terá todos os dados financeiros sem proteção. |

Depois, escolha onde salvar: aparelho, Google Drive ou outro app de arquivos. Se o sistema
encerrar o app nesse meio tempo, o backup falha com um aviso; ele nunca é gravado sem a senha escolhida.

## Restaurar

**Restaurar backup** abre um arquivo `.contacerta`:

1. Se o backup for protegido, o app pede a senha. Com senha errada aparece "Senha incorreta ou arquivo
   danificado" e **nada é alterado**.
2. O conteúdo inteiro é conferido antes de gravar: formato, versão, referências entre cadastros, valores
   e os dois lados de cada transferência. Arquivo de outro app, de versão mais nova ou danificado é
   recusado sem alterar nada.
3. Se o app já tiver dados, você escolhe:
   - **Mesclar**: acrescenta os lançamentos que faltam, ignorando os iguais aos que já existem (mesma
     data, conta, descrição e valores). Junta contas, categorias, subcategorias e grupos com o mesmo
     nome e mantém as suas metas.
   - **Substituir tudo** (pede uma segunda confirmação): o aparelho fica igual ao backup. O que não
     estiver no backup é excluído.
4. Tudo é gravado de uma vez: se algo falhar, nada muda. Com conta ativa, o resultado é sincronizado
   para a nuvem e para os outros aparelhos.

Num aparelho novo (ou depois de apagar os dados), a restauração grava tudo direto, sem perguntar o modo.

A chave que protege o banco do aparelho fica no próprio aparelho. Se ele for restaurado de fábrica, os
dados só voltam pela conta na nuvem ou por um backup.

## Apagar todos os dados deste aparelho

Funciona com ou sem conta, também sem internet. Pede duas confirmações e então:

- apaga lançamentos, cadastros, metas, histórico de importações e o estado da sincronização;
- volta as configurações ao padrão (tema, bloqueio, ocultar valores, período);
- encerra a sessão da conta **só neste aparelho**.

Os dados na nuvem continuam lá. O app volta à primeira abertura.

## Excluir minha conta

Em **Conta e sincronização → Excluir minha conta**, com duas confirmações. É preciso estar conectado. A
conta e todos os dados são apagados na nuvem. Os dados deste aparelho só são apagados **depois** que a
nuvem confirma a exclusão: se der erro, nada é apagado e você pode tentar de novo.

## Para desenvolvedores

- **Backup**: `data/.../backup/`:
  - `BackupCripto` (PBKDF2 + AES-GCM);
  - `FormatoBackup` (manifesto e constantes);
  - `BackupWriter` (gravação do ZIP);
  - `RestaurarBackup` (leitura, validação e modo substituir);
  - `MesclaBackup` (modo mesclar, com a regra U1).

  Os registros usam o mesmo JSON da sincronização (`CodecSync`).
- **Dados**: `data/.../repo/ApagarDadosLocais.kt` e `data/.../sync/ExcluirContaRepository.kt`.
- **Edge Function**: `supabase/functions/delete-account/index.ts` apaga o usuário do Auth; as linhas do
  app saem em cascata, numa transação.
- **Bloqueio**: `app/.../seguranca/` (`BloqueioPolicy`, `BloqueioApp` com `ProcessLifecycleOwner`,
  `Autenticador` com `BiometricPrompt`, `TelaBloqueio`). A proteção dos recentes fica em `MainActivity`.
- **Telas**: `app/.../ui/seguranca/` (tela e diálogos de backup e de apagar dados) e
  `app/.../ui/conta/ContaSincronizacaoScreen.kt` (excluir conta).
- **Testes**:
  - JVM: `BackupCriptoTest`, `BackupRestauracaoTest`, `ApagarDadosLocaisTest`, `BloqueioPolicyTest` e
    `SegurancaScreenshotTest`;
  - instrumentado: `SegurancaFluxoTest`, com autenticador e nuvem falsos;
  - Edge Function: `node --test supabase/functions/delete-account/index.test.ts`, com o Supabase local
    rodando.
