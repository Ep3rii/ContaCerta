-- Contrato do esquema na nuvem (Supabase / PostgreSQL) — ContaCerta v1
-- Fonte para supabase/migrations/. Ver data-model.md e sync-protocol.md.
-- Regras: dinheiro em bigint (centavos); RLS em todas as tabelas; exclusão lógica (deleted_at);
-- "última alteração vence" por updated_at; revision global para pull incremental.

create sequence if not exists public.sync_revision_seq;

-- ---------------------------------------------------------------------------
-- Funções de trigger comuns
-- ---------------------------------------------------------------------------

-- 1) Last-write-wins: ignora updates mais antigos (ou empate com device_id menor/igual).
create or replace function public.lww_guard() returns trigger
language plpgsql as $$
begin
  if (new.updated_at < old.updated_at)
     or (new.updated_at = old.updated_at and new.device_id <= old.device_id) then
    return null; -- descarta a alteração; o cliente corrige no próximo pull
  end if;
  -- Tombstone é definitivo: um registro excluído nunca volta a ficar ativo (FR-030).
  if old.deleted_at is not null then
    new.deleted_at := old.deleted_at;
  end if;
  return new;
end $$;

-- 2) Revisão monotônica atribuída pelo servidor (cursor do pull).
create or replace function public.bump_revision() returns trigger
language plpgsql as $$
begin
  new.revision := nextval('public.sync_revision_seq');
  new.user_id := coalesce(new.user_id, auth.uid());
  return new;
end $$;

-- Colunas comuns a todas as tabelas sincronizáveis:
--   id uuid pk, user_id uuid, created_at, updated_at, deleted_at timestamptz,
--   device_id text, revision bigint

-- ---------------------------------------------------------------------------
-- Tabelas
-- ---------------------------------------------------------------------------

create table public.grupos (
  id          uuid primary key,
  user_id     uuid not null default auth.uid() references auth.users(id) on delete cascade,
  nome        text not null check (char_length(nome) between 1 and 40),
  nome_norm   text not null,
  faixa       text not null check (faixa in ('NECESSIDADES','DESEJOS','FUTURO','NENHUMA')),
  arquivado   boolean not null default false,
  ordem       int not null default 0,
  created_at  timestamptz not null,
  updated_at  timestamptz not null,
  deleted_at  timestamptz,
  device_id   text not null,
  revision    bigint not null
);
create unique index grupos_nome_unico on public.grupos (user_id, nome_norm) where deleted_at is null;

create table public.contas (
  id            uuid primary key,
  user_id       uuid not null default auth.uid() references auth.users(id) on delete cascade,
  nome          text not null check (char_length(nome) between 1 and 60),
  nome_norm     text not null,
  tipo          text not null check (tipo in ('CORRENTE','POUPANCA','INVESTIMENTO','CARTEIRA','CARTAO_OUTROS')),
  saldo_inicial bigint not null default 0,
  cor           int not null,
  icone         text not null,
  arquivada     boolean not null default false,
  ordem         int not null default 0,
  created_at    timestamptz not null,
  updated_at    timestamptz not null,
  deleted_at    timestamptz,
  device_id     text not null,
  revision      bigint not null
);
create unique index contas_nome_unico on public.contas (user_id, nome_norm) where deleted_at is null;

create table public.categorias (
  id               uuid primary key,
  user_id          uuid not null default auth.uid() references auth.users(id) on delete cascade,
  nome             text not null check (char_length(nome) between 1 and 60),
  nome_norm        text not null,
  tipo             text not null check (tipo in ('RECEITA','DESPESA','TRANSFERENCIA','AMBOS')),
  grupo_padrao_id  uuid references public.grupos(id) deferrable initially deferred,
  arquivada        boolean not null default false,
  ordem            int not null default 0,
  created_at       timestamptz not null,
  updated_at       timestamptz not null,
  deleted_at       timestamptz,
  device_id        text not null,
  revision         bigint not null
);
create unique index categorias_nome_unico on public.categorias (user_id, nome_norm) where deleted_at is null;

create table public.subcategorias (
  id            uuid primary key,
  user_id       uuid not null default auth.uid() references auth.users(id) on delete cascade,
  categoria_id  uuid not null references public.categorias(id) deferrable initially deferred,
  nome          text not null check (char_length(nome) between 1 and 60),
  nome_norm     text not null,
  arquivada     boolean not null default false,
  created_at    timestamptz not null,
  updated_at    timestamptz not null,
  deleted_at    timestamptz,
  device_id     text not null,
  revision      bigint not null
);
create unique index subcategorias_nome_unico on public.subcategorias (categoria_id, nome_norm) where deleted_at is null;

create table public.lancamentos (
  id                  uuid primary key,
  user_id             uuid not null default auth.uid() references auth.users(id) on delete cascade,
  data                date not null,
  tipo                text not null check (tipo in ('ENTRADA','SAIDA','TRANSFERENCIA','MISTO')),
  conta_id            uuid not null references public.contas(id) deferrable initially deferred,
  conta_vinculada_id  uuid references public.contas(id) deferrable initially deferred,
  descricao           text not null check (char_length(descricao) between 1 and 140),
  descricao_norm      text not null,
  categoria_id        uuid not null references public.categorias(id) deferrable initially deferred,
  subcategoria_id     uuid references public.subcategorias(id) deferrable initially deferred,
  grupo_id            uuid not null references public.grupos(id) deferrable initially deferred,
  entrada             bigint not null default 0 check (entrada >= 0 and entrada <= 99999999999),
  saida               bigint not null default 0 check (saida >= 0 and saida <= 99999999999),
  transf_entrada      bigint not null default 0 check (transf_entrada >= 0 and transf_entrada <= 99999999999),
  transf_saida        bigint not null default 0 check (transf_saida >= 0 and transf_saida <= 99999999999),
  observacao          text check (observacao is null or char_length(observacao) <= 500),
  origem              text not null check (origem in ('MANUAL','IMPORTACAO')),
  importacao_id       uuid,
  transferencia_id    uuid,
  eh_transferencia    boolean not null,
  dedupe_key          text not null,
  created_at          timestamptz not null,
  updated_at          timestamptz not null,
  deleted_at          timestamptz,
  device_id           text not null,
  revision            bigint not null,
  check (conta_vinculada_id is null or conta_vinculada_id <> conta_id)
);
create index lancamentos_user_revision on public.lancamentos (user_id, revision);
create index lancamentos_transferencia on public.lancamentos (transferencia_id) where transferencia_id is not null;

create table public.config_usuario (
  user_id                uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  meta_necessidades_pct  int not null default 50,
  meta_desejos_pct       int not null default 30,
  meta_futuro_pct        int not null default 20,
  created_at             timestamptz not null,
  updated_at             timestamptz not null,
  deleted_at             timestamptz,
  device_id              text not null,
  revision               bigint not null,
  check (meta_necessidades_pct + meta_desejos_pct + meta_futuro_pct = 100),
  check (meta_necessidades_pct between 0 and 100 and meta_desejos_pct between 0 and 100
         and meta_futuro_pct between 0 and 100)
);

-- Índices de cursor para as demais tabelas
create index grupos_user_revision        on public.grupos (user_id, revision);
create index contas_user_revision        on public.contas (user_id, revision);
create index categorias_user_revision    on public.categorias (user_id, revision);
create index subcategorias_user_revision on public.subcategorias (user_id, revision);

-- ---------------------------------------------------------------------------
-- Triggers (nomes ordenados: a_lww roda antes de b_revision)
-- ---------------------------------------------------------------------------
do $$
declare t text;
begin
  foreach t in array array['grupos','contas','categorias','subcategorias','lancamentos','config_usuario']
  loop
    execute format('create trigger a_lww before update on public.%I
                    for each row execute function public.lww_guard()', t);
    execute format('create trigger b_revision before insert or update on public.%I
                    for each row execute function public.bump_revision()', t);
  end loop;
end $$;

-- ---------------------------------------------------------------------------
-- Row Level Security (FR-032): cada usuário só lê/escreve as próprias linhas.
-- Sem política de DELETE: exclusão é lógica; remoção física só pela Edge Function delete-account.
-- ---------------------------------------------------------------------------
do $$
declare t text;
begin
  foreach t in array array['grupos','contas','categorias','subcategorias','lancamentos','config_usuario']
  loop
    execute format('alter table public.%I enable row level security', t);
    execute format('alter table public.%I force row level security', t);
    execute format('create policy %I on public.%I for select using (user_id = auth.uid())',
                   t || '_select', t);
    execute format('create policy %I on public.%I for insert with check (user_id = auth.uid())',
                   t || '_insert', t);
    execute format('create policy %I on public.%I for update using (user_id = auth.uid())
                    with check (user_id = auth.uid())', t || '_update', t);
  end loop;
end $$;

-- Testes obrigatórios (supabase/tests, pgTAP): usuário A não lê/escreve linhas de B; update mais
-- antigo é ignorado; tombstone não é revertido; unicidade por nome_norm entre não excluídos;
-- revision cresce a cada escrita.
