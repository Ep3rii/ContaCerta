-- T131 — testes pgTAP do esquema da nuvem (contracts/supabase-schema.sql):
-- RLS entre usuários, "última alteração vence", tombstone definitivo, unicidade por nome_norm entre não
-- excluídos, revision crescente e ausência de DELETE físico.
-- Rodar: npx supabase test db
begin;
create extension if not exists pgtap with schema extensions;
select plan(16);

-- Dois usuários fictícios (dados de teste, nunca reais).
insert into auth.users (id, email) values
  ('00000000-0000-0000-0000-00000000000a', 'a@teste.local'),
  ('00000000-0000-0000-0000-00000000000b', 'b@teste.local');

create function pg_temp.como(usuario uuid) returns void language plpgsql as $$
begin
  perform set_config('role', 'authenticated', true);
  perform set_config('request.jwt.claims', json_build_object('sub', usuario, 'role', 'authenticated')::text, true);
end $$;

-- Usuário A cria um grupo.
select pg_temp.como('00000000-0000-0000-0000-00000000000a');
insert into public.grupos (id, nome, nome_norm, faixa, created_at, updated_at, device_id)
values ('10000000-0000-0000-0000-000000000001', 'Necessidades', 'necessidades', 'NECESSIDADES',
        '2026-03-01T10:00:00Z', '2026-03-01T10:00:00Z', 'aparelho-a');
select is((select user_id from public.grupos where id = '10000000-0000-0000-0000-000000000001'),
          '00000000-0000-0000-0000-00000000000a'::uuid, 'user_id vem do token');
select ok((select revision from public.grupos where id = '10000000-0000-0000-0000-000000000001') > 0, 'revision atribuída');

-- RLS: B não vê, não altera e não grava em nome de A.
select pg_temp.como('00000000-0000-0000-0000-00000000000b');
select is((select count(*) from public.grupos), 0::bigint, 'B não lê linhas de A');
update public.grupos set nome = 'Invadido', updated_at = '2030-01-01T00:00:00Z', device_id = 'zzz'
 where id = '10000000-0000-0000-0000-000000000001';
select throws_ok(
  $$insert into public.grupos (id, user_id, nome, nome_norm, faixa, created_at, updated_at, device_id)
    values ('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-00000000000a', 'X', 'x', 'NENHUMA',
            now(), now(), 'b')$$,
  '42501', null, 'B não grava linhas com o user_id de A');

select pg_temp.como('00000000-0000-0000-0000-00000000000a');
select is((select nome from public.grupos where id = '10000000-0000-0000-0000-000000000001'), 'Necessidades', 'update de B não alterou');

-- LWW: alteração mais antiga é descartada; empate desempata pelo device_id maior.
create temp table rev as select revision as r from public.grupos where id = '10000000-0000-0000-0000-000000000001';
update public.grupos set nome = 'Antigo', updated_at = '2026-02-01T00:00:00Z', device_id = 'aparelho-z'
 where id = '10000000-0000-0000-0000-000000000001';
select is((select nome from public.grupos where id = '10000000-0000-0000-0000-000000000001'), 'Necessidades', 'update mais antigo ignorado');
update public.grupos set nome = 'Empate menor', updated_at = '2026-03-01T10:00:00Z', device_id = 'aparelho-0'
 where id = '10000000-0000-0000-0000-000000000001';
select is((select nome from public.grupos where id = '10000000-0000-0000-0000-000000000001'), 'Necessidades', 'empate com device_id menor ignorado');
update public.grupos set nome = 'Empate maior', updated_at = '2026-03-01T10:00:00Z', device_id = 'aparelho-b'
 where id = '10000000-0000-0000-0000-000000000001';
select is((select nome from public.grupos where id = '10000000-0000-0000-0000-000000000001'), 'Empate maior', 'empate com device_id maior vence');
select ok((select revision from public.grupos where id = '10000000-0000-0000-0000-000000000001') > (select r from rev), 'revision cresce a cada escrita');

-- Tombstone definitivo.
update public.grupos set deleted_at = '2026-03-02T00:00:00Z', updated_at = '2026-03-02T00:00:00Z', device_id = 'aparelho-a'
 where id = '10000000-0000-0000-0000-000000000001';
update public.grupos set deleted_at = null, nome = 'Ressuscitado', updated_at = '2026-04-01T00:00:00Z', device_id = 'aparelho-a'
 where id = '10000000-0000-0000-0000-000000000001';
select isnt((select deleted_at from public.grupos where id = '10000000-0000-0000-0000-000000000001'), null, 'tombstone não é revertido');

-- Unicidade por nome_norm só entre não excluídos.
insert into public.contas (id, nome, nome_norm, tipo, cor, icone, created_at, updated_at, device_id)
values ('20000000-0000-0000-0000-000000000001', 'Itaú', 'itau', 'CORRENTE', 0, 'banco', now(), now(), 'a');
select throws_ok(
  $$insert into public.contas (id, nome, nome_norm, tipo, cor, icone, created_at, updated_at, device_id)
    values ('20000000-0000-0000-0000-000000000002', 'ITAU', 'itau', 'CORRENTE', 0, 'banco', now(), now(), 'b')$$,
  '23505', null, 'nome_norm duplicado é recusado (mescla no app)');
select lives_ok(
  $$insert into public.grupos (id, nome, nome_norm, faixa, created_at, updated_at, device_id)
    values ('10000000-0000-0000-0000-000000000003', 'Necessidades', 'necessidades', 'NECESSIDADES', now(), now(), 'a')$$,
  'mesmo nome de um registro excluído é permitido');

-- Usuários diferentes podem ter cadastros com o mesmo nome.
select pg_temp.como('00000000-0000-0000-0000-00000000000b');
select lives_ok(
  $$insert into public.contas (id, nome, nome_norm, tipo, cor, icone, created_at, updated_at, device_id)
    values ('20000000-0000-0000-0000-000000000003', 'Itaú', 'itau', 'CORRENTE', 0, 'banco', now(), now(), 'b')$$,
  'outro usuário pode ter o mesmo nome');

-- Sem DELETE físico pelo app.
select pg_temp.como('00000000-0000-0000-0000-00000000000a');
delete from public.contas where id = '20000000-0000-0000-0000-000000000001';
select is((select count(*) from public.contas where id = '20000000-0000-0000-0000-000000000001'), 1::bigint, 'DELETE não remove (sem política)');

-- Metas: soma 100.
select throws_ok(
  $$insert into public.config_usuario (meta_necessidades_pct, meta_desejos_pct, meta_futuro_pct, created_at, updated_at, device_id)
    values (60, 30, 20, now(), now(), 'a')$$,
  '23514', null, 'metas que não somam 100 são recusadas');

-- Transferência não pode ter a mesma conta dos dois lados.
insert into public.categorias (id, nome, nome_norm, tipo, created_at, updated_at, device_id)
values ('30000000-0000-0000-0000-000000000001', 'TRANSF SAIDA', 'transf saida', 'TRANSFERENCIA', now(), now(), 'a');
select throws_ok(
  $$insert into public.lancamentos (id, data, tipo, conta_id, conta_vinculada_id, descricao, descricao_norm, categoria_id, grupo_id,
      transf_saida, origem, eh_transferencia, dedupe_key, created_at, updated_at, device_id)
    values ('40000000-0000-0000-0000-000000000001', '2026-03-10', 'TRANSFERENCIA', '20000000-0000-0000-0000-000000000001',
      '20000000-0000-0000-0000-000000000001', 'Reserva', 'reserva', '30000000-0000-0000-0000-000000000001',
      '10000000-0000-0000-0000-000000000003', 100, 'MANUAL', true, 'k', now(), now(), 'a')$$,
  '23514', null, 'conta vinculada igual à conta é recusada');

select * from finish();
rollback;
