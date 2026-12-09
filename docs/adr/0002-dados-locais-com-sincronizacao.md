# ADR 0002 — Dados locais (fonte de verdade) com sincronização na nuvem

- **Status**: Aceito (plano da feature 001, 2026-12-04 — detalhes em
  `specs/001-controle-financas-pessoais/research.md` R3, R6, R7)
- **Data**: 2026-12-04
- **Substituído em parte** (2026-12-08): o Supabase e o login foram removidos. A sincronização usa um arquivo cifrado na
  nuvem da própria pessoa ([spec 002](../../specs/002-sync-arquivo-nuvem/spec.md)).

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
- **Implementação (US7, 2026-12-05)**:
  - O motor roda no próprio processo. O WorkManager cuida dos gatilhos em segundo plano (gravação +5 s,
    periódico de 15 min, manual). Com o app em primeiro plano, o motor é chamado direto (ciclo ao
    abrir e pull a cada 30 s).
  - Uma exclusão local que perde para uma edição remota mais nova não ressuscita o registro: o
    tombstone é reemitido com `updated_at` posterior e enviado no mesmo ciclo.
    **Substituído em 2026-12-08**: vale a ação mais recente, também para exclusões (FR-010 da spec 002).
  - Login com Google implementado e desativado enquanto não houver `GOOGLE_WEB_CLIENT_ID` (e o
    provedor no Supabase).

## Alternativas consideradas

| Alternativa | Observação |
|-------------|------------|
| Firebase (Firestore + Auth) | Offline nativo, mas modelo NoSQL dificulta relatórios e exportação; custo por leitura. |
| Backend próprio | Mais controle, porém custo de operação e segurança fora do escopo. |
| Só local + backup em arquivo | Mais simples, mas não atende sincronização entre aparelhos. |

## Consequências

- Esquema SQL espelhado (local × nuvem) e migrações versionadas nos dois lados.
- Políticas RLS obrigatórias e testadas antes de qualquer release.
