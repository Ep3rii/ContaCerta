// T151 — testes da Edge Function `delete-account` contra o Supabase local (`npx supabase start`).
// Rodar: node --test supabase/functions/delete-account/index.test.ts
// Lê as chaves de `npx supabase status -o env` (nunca do repositório).
import { execSync } from "node:child_process";
import { randomUUID } from "node:crypto";
import assert from "node:assert/strict";
import { before, test } from "node:test";

const env: Record<string, string> = Object.fromEntries(
  execSync("npx supabase status -o env", { encoding: "utf8" })
    .split(/\r?\n/)
    .map((l) => l.split(/=(.*)/s).slice(0, 2).map((p) => p.trim().replace(/^"|"$/g, "")))
    .filter((p) => p.length === 2 && p[0]),
);
const API = env.API_URL ?? "http://127.0.0.1:54321";
const ANON = env.ANON_KEY;
const SERVICE = env.SERVICE_ROLE_KEY;
const FUNCAO = `${API}/functions/v1/delete-account`;

type Usuario = { id: string; token: string };

async function criarUsuario(): Promise<Usuario> {
  const email = `exclusao-${randomUUID().slice(0, 8)}@example.com`;
  const senha = randomUUID();
  const admin = { apikey: SERVICE, Authorization: `Bearer ${SERVICE}`, "Content-Type": "application/json" };
  const criado = await fetch(`${API}/auth/v1/admin/users`, {
    method: "POST",
    headers: admin,
    body: JSON.stringify({ email, password: senha, email_confirm: true }),
  });
  assert.equal(criado.status, 200);
  const login = await fetch(`${API}/auth/v1/token?grant_type=password`, {
    method: "POST",
    headers: { apikey: ANON, "Content-Type": "application/json" },
    body: JSON.stringify({ email, password: senha }),
  });
  const sessao = await login.json();
  const usuario = { id: sessao.user.id, token: sessao.access_token };
  // Um grupo e uma conta do usuário, gravados com o token dele (RLS).
  const agora = new Date().toISOString();
  for (const [tabela, extra] of [
    ["grupos", { faixa: "NECESSIDADES" }],
    ["contas", { tipo: "CORRENTE", saldo_inicial: 0, cor: 0, icone: "banco", arquivada: false }],
  ] as const) {
    const r = await fetch(`${API}/rest/v1/${tabela}`, {
      method: "POST",
      headers: { apikey: ANON, Authorization: `Bearer ${usuario.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        id: randomUUID(), nome: "Teste", nome_norm: "teste", ordem: 0,
        created_at: agora, updated_at: agora, device_id: "teste", ...extra,
      }),
    });
    assert.equal(r.status, 201, `insert em ${tabela}`);
  }
  return usuario;
}

async function linhas(tabela: string, userId: string): Promise<number> {
  const r = await fetch(`${API}/rest/v1/${tabela}?select=id&user_id=eq.${userId}`, {
    headers: { apikey: SERVICE, Authorization: `Bearer ${SERVICE}` },
  });
  return (await r.json()).length;
}

function chamar(token: string | null, corpo: unknown): Promise<Response> {
  const headers: Record<string, string> = { "Content-Type": "application/json", apikey: ANON };
  if (token) headers.Authorization = `Bearer ${token}`;
  return fetch(FUNCAO, { method: "POST", headers, body: JSON.stringify(corpo) });
}

let a: Usuario;
let b: Usuario;

before(async () => {
  a = await criarUsuario();
  b = await criarUsuario();
});

test("sem token responde 401", async () => {
  const r = await chamar(null, { confirmacao: "EXCLUIR" });
  assert.equal(r.status, 401);
  await r.body?.cancel();
});

test("token inválido responde 401", async () => {
  const r = await chamar("token-invalido", { confirmacao: "EXCLUIR" });
  assert.equal(r.status, 401);
  await r.body?.cancel();
});

test("sem a confirmação responde 400 e não apaga nada", async () => {
  const r = await chamar(a.token, {});
  assert.equal(r.status, 400);
  assert.deepEqual(await r.json(), { erro: "confirmacao_invalida" });
  assert.equal(await linhas("grupos", a.id), 1);
});

test("com a confirmação apaga só as linhas e o usuário de quem pediu", async () => {
  const r = await chamar(a.token, { confirmacao: "EXCLUIR" });
  assert.equal(r.status, 200);
  assert.deepEqual(await r.json(), { excluido: true });
  assert.equal(await linhas("grupos", a.id), 0);
  assert.equal(await linhas("contas", a.id), 0);
  assert.equal(await linhas("grupos", b.id), 1, "dados de outro usuário continuam");
  const usuario = await fetch(`${API}/auth/v1/admin/users/${a.id}`, {
    headers: { apikey: SERVICE, Authorization: `Bearer ${SERVICE}` },
  });
  assert.equal(usuario.status, 404);
  await usuario.body?.cancel();
});
