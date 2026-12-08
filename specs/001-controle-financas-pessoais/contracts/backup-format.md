# Contrato: Formato do backup completo

Requisitos: FR-025, FR-025a, US8-3. Decisão em [research.md](../research.md) (R8) e ADR 0004.

## Arquivo

- Extensão `.contacerta`, MIME `application/zip`. Nome sugerido `contacerta-backup-AAAAMMDD-HHMM.contacerta`.
- Conteúdo do ZIP:

| Entrada | Conteúdo |
| --- | --- |
| `manifest.json` | sempre em texto aberto |
| `data.json` | backup aberto (sem senha) |
| `data.bin` | backup com senha: `data.json` cifrado com AES-256-GCM |

## `manifest.json`

```json
{
  "formato": "contacerta-backup",
  "versao_formato": 1,
  "versao_esquema": 1,
  "gerado_em": "2026-12-04T18:30:00-03:00",
  "app_versao": "1.0.0",
  "cifrado": true,
  "kdf": { "algoritmo": "PBKDF2-HMAC-SHA256", "iteracoes": 600000, "salt_b64": "…16 bytes…" },
  "cifra": { "algoritmo": "AES-256-GCM", "nonce_b64": "…12 bytes…", "tag_bits": 128 },
  "contagens": { "contas": 10, "grupos": 9, "categorias": 22, "subcategorias": 40, "lancamentos": 8123 }
}
```

`kdf` e `cifra` só existem quando `cifrado = true`. O manifesto nunca contém dados financeiros.

## `data.json` (antes de cifrar)

```json
{
  "contas":        [ { "id": "uuid", "nome": "Nubank", "tipo": "CORRENTE", "saldo_inicial": 0, "cor": -16711936, "icone": "banco", "arquivada": false, "ordem": 0, "created_at": 0, "updated_at": 0, "deleted_at": null } ],
  "grupos":        [ … ],
  "categorias":    [ … ],
  "subcategorias": [ … ],
  "lancamentos":   [ { "id": "uuid", "data": "2026-03-10", "conta_id": "uuid", "descricao": "Supermercado", "entrada": 0, "saida": 48730, "transf_entrada": 0, "transf_saida": 0, "transferencia_id": null, "…": "…" } ],
  "config_usuario": { "meta_necessidades_pct": 50, "meta_desejos_pct": 30, "meta_futuro_pct": 20 }
}
```

- Campos iguais aos de [data-model.md](../data-model.md) e ao JSON da sincronização; valores em
  **centavos inteiros**; datas ISO `aaaa-mm-dd`; instantes em ISO-8601 UTC com milissegundos (ver R15).
- Inclui tombstones (`deleted_at`) para que o modo "substituir tudo" não ressuscite registros.
- Não inclui: sessão, tokens, e-mail, preferências do aparelho, histórico de importações.

## Geração

1. O usuário escolhe "Proteger com senha" (senha ≥ 8 caracteres, digitada duas vezes) ou "Sem senha"
   (aviso: "Este arquivo terá todos os seus dados financeiros sem proteção").
2. Gravação via Storage Access Framework ou compartilhamento.

## Restauração

1. Ler `manifest.json`; `formato` diferente ou `versao_formato` maior que a suportada → erro, nada muda.
2. Se `cifrado`: pedir a senha; derivar chave; decifrar `data.bin`. Falha de autenticação GCM → "Senha
   incorreta ou arquivo danificado", nada muda.
3. Validar todo o conteúdo (esquema, centavos, referências, pares de transferência) antes de gravar.
4. Se já houver dados: escolher "Substituir tudo" (dupla confirmação) ou "Mesclar".
   - **Substituir tudo**: em uma transação, os registros atuais ausentes do backup recebem
     `deleted_at` (tombstone, `dirty`); os do backup são gravados com `dirty = true`.
   - **Mesclar**: lançamentos com `id` já existente ou com `dedupe_key` existente são ignorados;
     cadastros com o mesmo `nome_norm` são mesclados (regra U1); o resto é inserido como `dirty`.
5. Com conta ativa, a sincronização propaga o resultado. Qualquer erro → rollback, nada muda.

## Compatibilidade

`versao_formato` 2 (arquivo de sincronização, spec 002): `compressao: "gzip"` indica que os dados foram
comprimidos antes de cifrar, e `contagens` vem vazio. Os backups continuam no formato 1.

`versao_esquema` menor que a atual → migração em memória antes da validação. Testes de contrato:
gerar → restaurar em instalação limpa → bancos equivalentes; senha errada → nada muda.
