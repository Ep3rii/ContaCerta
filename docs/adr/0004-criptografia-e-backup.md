# ADR 0004 — Criptografia local, bloqueio e formato de backup

- **Status**: Aceito
- **Data**: 2026-12-04

## Contexto

A spec 001 exige dados criptografados no aparelho (FR-032), bloqueio por biometria ou credencial
(FR-033), conteúdo oculto nos recentes (FR-034) e backup completo com senha opcional, restaurável no
modo "substituir tudo" ou "mesclar" (FR-025, FR-025a).

## Decisão

- **Banco**: SQLCipher via Room. Chave aleatória de 256 bits, guardada cifrada com uma chave AES-GCM do
  Android Keystore. A sessão do Supabase usa o mesmo esquema.
- **Bloqueio**: `BiometricPrompt` (biometria forte ou credencial do aparelho); tempo em segundo plano
  configurável (imediatamente, 30 s, 1 min padrão, 5 min, 15 min).
- **Recentes**: `setRecentsScreenshotEnabled(false)` na API 33+; `FLAG_SECURE` nas APIs 26–32.
- **Backup**: ZIP `.contacerta` com `manifest.json` aberto e dados em JSON. Com senha: AES-256-GCM com
  chave PBKDF2-HMAC-SHA256 (600.000 iterações, salt de 16 bytes). Restauração valida tudo antes e
  aplica em uma transação.

## Alternativas consideradas

| Alternativa | Por que não |
| --- | --- |
| Criptografia por campo | Impede filtros e somas em SQL (SC-005) |
| Só a criptografia de disco do Android | Não é verificável pelo app |
| Argon2 para a senha do backup | Exige biblioteca nativa; PBKDF2 com 600k iterações atende OWASP |
| Copiar o arquivo SQLCipher como backup | Atrela o backup à chave do aparelho e à versão do esquema |
| PIN próprio do app | Menos seguro e mais código que o bloqueio do sistema |

## Consequências

- Perda da chave do Keystore (ex.: restauração de fábrica) torna o banco local ilegível: os dados vêm
  da nuvem (se logado) ou de um backup. Isso é comunicado na tela de Segurança.
- Senha do backup não é recuperável; o app avisa antes de gerar.
