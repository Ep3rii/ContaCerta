// Edge Function `delete-account` (FR-035, US8-4) — contrato em
// specs/001-controle-financas-pessoais/contracts/edge-functions.md.
//
// Apaga o usuário do Supabase Auth com a service role, que nunca fica no app. Todas as tabelas do app
// referenciam `auth.users` com `on delete cascade` (e as referências entre elas são deferrable), então a
// exclusão do usuário remove todas as linhas dele numa única transação. Não registra dados do usuário
// além do id truncado.

const URL_BASE = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_ROLE = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

function resposta(status: number, corpo: Record<string, unknown>): Response {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

async function usuarioDoToken(token: string): Promise<string | null> {
  const r = await fetch(`${URL_BASE}/auth/v1/user`, {
    headers: { Authorization: `Bearer ${token}`, apikey: SERVICE_ROLE },
  });
  if (!r.ok) return null;
  const usuario = await r.json();
  return typeof usuario?.id === "string" ? usuario.id : null;
}

export async function tratar(req: Request): Promise<Response> {
  if (req.method !== "POST") return resposta(405, { erro: "metodo_nao_permitido" });
  const token = (req.headers.get("Authorization") ?? "").replace(/^Bearer\s+/i, "").trim();
  if (!token) return resposta(401, { erro: "nao_autenticado" });
  try {
    const userId = await usuarioDoToken(token);
    if (!userId) return resposta(401, { erro: "nao_autenticado" });

    let corpo: unknown = null;
    try {
      corpo = await req.json();
    } catch {
      corpo = null;
    }
    if ((corpo as { confirmacao?: unknown } | null)?.confirmacao !== "EXCLUIR") {
      return resposta(400, { erro: "confirmacao_invalida" });
    }

    const r = await fetch(`${URL_BASE}/auth/v1/admin/users/${userId}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${SERVICE_ROLE}`, apikey: SERVICE_ROLE },
    });
    if (!r.ok) {
      console.error(`delete-account: falha ${r.status} para ${userId.slice(0, 8)}`);
      return resposta(500, { erro: "falha_interna" });
    }
    console.log(`delete-account: conta ${userId.slice(0, 8)} excluída`);
    return resposta(200, { excluido: true });
  } catch (e) {
    console.error(`delete-account: erro ${e instanceof Error ? e.name : "desconhecido"}`);
    return resposta(500, { erro: "falha_interna" });
  }
}

Deno.serve(tratar);
