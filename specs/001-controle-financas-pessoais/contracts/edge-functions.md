# Contrato: Edge Functions (Supabase)

## `delete-account` (FR-035, US8-4)

Única lógica de servidor da v1. Necessária porque apagar o usuário do Auth exige a service role, que
nunca fica no app.

### Requisição

```http
POST /functions/v1/delete-account
Authorization: Bearer <access_token do usuário>
Content-Type: application/json

{ "confirmacao": "EXCLUIR" }
```

### Comportamento

1. Valida o JWT e obtém `user_id` (rejeita sem token → 401).
2. Exige `confirmacao == "EXCLUIR"` (o app só envia após a dupla confirmação) → senão 400.
3. Com a service role, em uma transação: apaga as linhas do usuário em `lancamentos`,
   `subcategorias`, `categorias`, `contas`, `grupos`, `config_usuario`; depois chama
   `auth.admin.deleteUser(user_id)`.
4. Não registra em log nenhum dado do usuário além do `user_id` truncado.

### Respostas

| Status | Corpo | Significado |
| --- | --- | --- |
| 200 | `{ "excluido": true }` | Tudo apagado; o app apaga o banco local, a sessão e volta à tela inicial |
| 400 | `{ "erro": "confirmacao_invalida" }` | Faltou a confirmação |
| 401 | `{ "erro": "nao_autenticado" }` | Token ausente/inválido — o app pede novo login |
| 500 | `{ "erro": "falha_interna" }` | Nada é apagado localmente; o app mostra erro e permite tentar de novo |

### Regra do app

Os dados locais só são apagados depois do 200. Sem internet, a opção mostra "É preciso estar conectado
para excluir a conta".
