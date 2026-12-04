# ADR 0002 — Dados locais (fonte de verdade) com sincronização na nuvem

- **Status**: Aceito (plano da feature 001, 2026-12-04 — detalhes em
  `specs/001-controle-financas-pessoais/research.md` R3, R6, R7)
- **Data**: 2026-12-04

## Contexto

A spec 001 exige funcionamento 100% offline (FR-027), sincronização entre aparelhos (FR-029–031),
isolamento por usuário (FR-032) e exclusão total da conta (FR-035).

## Decisão

- **Local**: Room/SQLite criptografado é a fonte de verdade do aparelho. Valores em centavos (`Long`),
  datas como `LocalDate` (sem fuso).
- **Nuvem**: Supabase (PostgreSQL + Auth + Row Level Security) via SDK Kotlin.
- **Sincronização**: cada registro tem `id` UUID gerado no aparelho, `updated_at`, `deleted_at`
  (exclusão lógica) e marca `pendente`. WorkManager envia pendentes e baixa alterações desde o último
  cursor; conflito por registro resolvido por "última alteração vence" (`updated_at`).
- **Refinamentos do plano 001**:
  - Criptografia local com SQLCipher; chave aleatória protegida pelo Android Keystore.
  - Cursor de pull pela `revision` atribuída pelo servidor (não pelo relógio do aparelho); LWW
    aplicado por trigger no servidor; tombstones nunca são revertidos.
  - Contas, categorias, subcategorias e grupos são únicos por nome normalizado; conflito de nome entre
    aparelhos é resolvido mesclando no registro da nuvem (FR-030a).
  - Transferências criadas no app são dois lançamentos ligados por `transferencia_id`, sincronizados
    em par (FR-001a).
  - Login: código OTP de 6 dígitos por e-mail (expira em 10 min) ou Google via Credential Manager.
  - Exclusão de conta pela Edge Function `delete-account` (única lógica de servidor).
  - Sem Supabase Realtime na v1: polling a cada 30 s em primeiro plano atende o SC-006.

## Alternativas consideradas

| Alternativa | Observação |
|-------------|------------|
| Firebase (Firestore + Auth) | Offline nativo, mas modelo NoSQL dificulta relatórios e exportação; custo por leitura. |
| Backend próprio | Mais controle, porém custo de operação e segurança fora do escopo. |
| Só local + backup em arquivo | Mais simples, mas não atende sincronização entre aparelhos. |

## Consequências

- Esquema SQL espelhado (local × nuvem) e migrações versionadas nos dois lados.
- Políticas RLS obrigatórias e testadas antes de qualquer release.
