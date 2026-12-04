# Contrato: Protocolo de sincronização

Contrato entre o app (`:data/sync`) e a nuvem ([supabase-schema.sql](supabase-schema.sql)). Requisitos:
FR-027–FR-031, FR-030a, FR-001a, SC-006, SC-007. Decisões em [research.md](../research.md) (R7).

## Pré-condições

- Usuário autenticado (sessão Supabase válida). Sem sessão, nada é enviado e o estado é "Pendente"
  (se houver alterações) ou fica oculto (sem conta).
- `device_id`: UUID gerado na instalação (DataStore), enviado em toda escrita.

## Tabelas e ordem de processamento

| Ordem | Tabela | Chave de unicidade (entre não excluídos) |
| --- | --- | --- |
| 1 | `grupos` | `(user_id, nome_norm)` |
| 2 | `contas` | `(user_id, nome_norm)` |
| 3 | `categorias` | `(user_id, nome_norm)` |
| 4 | `subcategorias` | `(categoria_id, nome_norm)` |
| 5 | `lancamentos` | — (`id`) |
| 6 | `config_usuario` | `user_id` |

## Ciclo de sincronização (um `SyncWorker`, nunca dois ao mesmo tempo)

1. **Push**, tabela por tabela na ordem acima, em lotes de até 500 registros com `dirty = true`:
   - `upsert` por `id` (Postgrest `on_conflict=id`) com todos os campos do registro, incluindo
     `updated_at`, `deleted_at` e `device_id`.
   - Resposta OK → marcar `dirty = false` **somente se** o `updated_at` local não mudou durante o envio.
   - Lado de transferência: os dois registros com o mesmo `transferencia_id` vão sempre no mesmo lote.
2. **Conflito de unicidade (HTTP 409 / `23505`)** em cadastro → regra de mescla (abaixo) e repete o lote.
3. **Pull**, tabela por tabela na mesma ordem: `select * where revision > cursor order by revision
   limit 1000`, repetindo até esgotar. Para cada registro recebido:
   - inexistente localmente → inserir;
   - existe e `dirty = false` → substituir;
   - existe e `dirty = true` → aplicar LWW local (`updated_at`, depois `device_id`); se o remoto vencer,
     substituir e `dirty = false`; se o local vencer, manter (será reenviado);
   - `deleted_at` preenchido → marcar como excluído localmente (nunca reativar).
   - Lançamentos com `transferencia_id` são aplicados em pares dentro de uma transação; um lado sem o
     par fica oculto das telas até o par chegar.
   - Ao final de cada tabela, gravar o novo cursor (maior `revision` recebido).
4. Atualizar estado: "Sincronizado" + data/hora (sucesso), "Erro" (falha) com código em `SyncLog`.

## Mescla de cadastros por nome (FR-030a)

Quando o push de um cadastro local `L` falha por unicidade:

1. Buscar na nuvem o registro ativo `R` com o mesmo `nome_norm` (mesmo escopo).
2. Em uma transação local: inserir/atualizar `R` localmente (`dirty = false`); reapontar todas as
   referências de `L` para `R.id` (lançamentos: `conta_id`, `conta_vinculada_id`, `categoria_id`,
   `subcategoria_id`, `grupo_id`; categorias: `grupo_padrao_id`; subcategorias: `categoria_id`)
   marcando os registros alterados como `dirty`; apagar `L` fisicamente (nunca existiu na nuvem).
3. Para subcategorias, a mescla acontece depois da mescla da categoria-mãe.
4. Atributos de `R` (cor, tipo, faixa, ordem…) prevalecem; nada de `L` sobrescreve `R`.

## Primeiro login com dados locais (US7-1)

Todos os registros locais são marcados `dirty = true` e o ciclo normal roda: cadastros com o mesmo nome
são mesclados e os demais enviados. Não há duplicação porque lançamentos têm `id` próprio e cadastros
são mesclados.

## Desfazer exclusão (FR-003) e tombstones definitivos

A nuvem nunca reativa um registro excluído. Por isso, "Desfazer" depois de o tombstone já ter sido
enviado restaura o lançamento (ou o par de transferência) **com novo `id`**, criado como registro novo.
Se o tombstone ainda não foi enviado, o registro local é só reativado. O atraso de 5 s do push após
gravações torna o primeiro caso raro.

## Sair da conta (US7-6)

- **Manter dados**: apaga sessão e cursores; registros ficam locais. Um novo login (mesma conta ou
  outra) segue a regra de primeiro login.
- **Apagar dados**: apaga sessão, cursores e o banco local (recriado vazio).

## Gatilhos

| Gatilho | Comportamento |
| --- | --- |
| Gravação local | `OneTimeWork` único (`REPLACE` com atraso de 5 s), restrição `CONNECTED` |
| Periódico | `PeriodicWork` 15 min, restrição `CONNECTED` |
| App em primeiro plano | ciclo completo imediato ao abrir/voltar ao app e pull a cada 30 s enquanto houver sessão (SC-006) |
| Botão "Sincronizar agora" | `OneTimeWork` imediato (FR-031) |
| Rede volta | o WorkManager executa o trabalho pendente |

## Erros

| Situação | Ação |
| --- | --- |
| Sem rede | estado "Pendente"; nova tentativa pelo WorkManager (backoff exponencial) |
| 401 / sessão expirada | estado "Erro — entre novamente"; uso local continua |
| 409 / unicidade | regra de mescla |
| 4xx de validação | registro fica `dirty`, erro registrado em `SyncLog` com id do registro (sem conteúdo) |
| 5xx / timeout | backoff, máximo 5 tentativas por ciclo |

## Invariantes testadas (SC-007, 100 ciclos automatizados)

- Nenhum registro some sem tombstone; nenhum tombstone volta a ficar ativo.
- Nenhum cadastro duplicado por `nome_norm` após convergência.
- Os dois lados de toda transferência existem (ou nenhum) após convergência.
- Após todos os aparelhos sincronizarem sem edições novas, os bancos locais são idênticos.
