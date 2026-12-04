# Quickstart: validação ponta a ponta (ContaCerta v1)

Roteiro para provar que a feature 001 funciona. Não contém implementação; os detalhes estão em
[data-model.md](data-model.md) e [contracts/](contracts/).

## Pré-requisitos

- JDK 17, Android Studio (versão estável atual) com Android SDK da API alvo, emulador ou aparelho
  Android 8.0+ (API 26) e um aparelho/emulador intermediário (≈ 4 GB RAM) para medir desempenho.
- Docker + [Supabase CLI](https://supabase.com/docs/guides/cli) para a nuvem local.
- `local.properties` (não versionado) com `SUPABASE_URL`, `SUPABASE_ANON_KEY` e
  `GOOGLE_WEB_CLIENT_ID`.
- Protótipo de referência em `docs/referencia/financas-pessoal.html` e a planilha de teste em
  `domain/src/test/resources/fixtures/` (geram os números "golden" do SC-002).

## 1. Qualidade e testes automatizados

```bash
./gradlew ktlintCheck detekt lint
./gradlew :domain:test                 # regras de cálculo + golden tests vs. protótipo (SC-002)
./gradlew :data:testDebugUnitTest      # importação/exportação, backup, mescla, sync (Robolectric)
./gradlew :app:testDebugUnitTest       # ViewModels + screenshots Roborazzi (vazio/carregado/erro)
./gradlew koverVerify                  # ≥ 90% :domain, ≥ 70% total
./gradlew connectedDebugAndroidTest    # migrações Room, SQLCipher, Compose UI tests
supabase start && supabase test db     # RLS e triggers (pgTAP)
./gradlew :data:syncIntegrationTest    # 100 ciclos offline/conflito/reconexão (SC-007)
```

Esperado: tudo verde; nenhum teste ignorado nas regras de domínio.

## 2. Offline e lançamentos (US1)

1. Instalar o debug em modo avião, escolher "Usar lista sugerida".
2. Criar a Saída de 10/03/2026, Nubank, "Supermercado", Alimentação/Mercado, R$ 487,30, Necessidades →
   aparece em vermelho; reiniciar o app → continua lá.
3. Tentar salvar sem descrição e com valor zero → erros nos campos.
4. Transferência de R$ 500,00 Inter → Banco do Brasil → um item na lista; em Contas, Inter "enviadas
   R$ 500,00" e BB "recebidas R$ 500,00"; Resultado igual; Transferido +R$ 500,00.
5. Excluir um lançamento → confirmação com descrição/data/valor → "Desfazer" por ≥ 5 s funciona.
6. No formulário, tipo "Entrada" não lista "Alimentação"; tipo "Saída" não lista "Receitas".

## 3. Visão geral e período (US2)

1. Importar a planilha de teste; selecionar Março/2026 → conferir Receitas, Despesas, Resultado,
   Transferido e quantidade contra os valores golden.
2. Ano "Todos" e escolher "Março" → o ano muda para o mais recente com dados.
3. Lançamento com data futura no mês → entra nos totais, marcado "futuro"; o saldo atual da conta não
   muda até a data.
4. Mês sem despesas → estados vazios nos gráficos. Fechar e reabrir → período lembrado.

## 4. Filtros (US3) e desempenho (SC-005)

1. Com 10.000 lançamentos (planilha de teste grande): buscar "pix", combinar conta + categoria + datas;
   rodapé com quantidade e totais sem transferências; ordenar e inverter.
2. Medir com Macrobenchmark: abertura a frio até a visão geral < 2 s; resposta do filtro < 300 ms;
   rolagem sem jank (60 fps).

## 5. Importação/exportação (US4, SC-003, SC-004)

1. Importar `.xlsx`, `.xls` e `.csv` de teste → resumo com abas lidas/ignoradas, importados,
   duplicados, sem data, cadastros criados.
2. Reimportar em "Acrescentar" → 0 importados, todos duplicados. "Desfazer última importação" → volta
   ao estado anterior.
3. Arquivo de 10.000 linhas → < 30 s no aparelho intermediário; 50.000 linhas → progresso e
   cancelamento sem travar.
4. Exportar CSV e abrir no Excel pt-BR → acentos, colunas e valores corretos sem ajuste. Exportar XLSX
   → datas e valores como números.

## 6. Cadastros e 50/30/20 (US5, US6)

1. Criar conta "Carteira" saldo R$ 100,00 e saída de R$ 30,00 → saldo atual R$ 70,00.
2. Excluir categoria em uso → pede destino ou arquivar.
3. Receitas R$ 10.000,00; Necessidades R$ 6.000,00; Desejos R$ 2.000,00; Futuro R$ 1.000,00 →
   60% (fora), 20% (dentro), 10% (fora) e alertas correspondentes. Metas 60/20/20 → recalcula.

## 7. Nuvem e sincronização (US7, SC-006)

1. `supabase start`; app A com dados locais → entrar com código de e-mail (Inbucket local mostra o
   código de 6 dígitos) → dados enviados.
2. App B (outro emulador) com a lista sugerida → entrar na mesma conta → nenhuma conta/categoria
   duplicada; todos os lançamentos de A aparecem em ≤ 1 min.
3. Editar o mesmo lançamento offline em A e B, reconectar → vence a edição mais recente.
4. Excluir em B → some em A e não volta.
5. Sair da conta em A escolhendo "apagar dados" → banco local vazio.

## 8. Segurança e backup (US8)

1. Ativar bloqueio (padrão 1 min) → ir para segundo plano 2 min → exige biometria/credencial.
2. Tela de recentes → miniatura sem conteúdo financeiro. "Ocultar valores" → `R$ ••••`.
3. Backup com senha → restaurar em instalação limpa com a senha → mesmos dados; senha errada → nada
   muda. Restaurar sobre dados existentes → pergunta "Substituir tudo" ou "Mesclar".
4. "Excluir minha conta" (online) → dupla confirmação → dados apagados na nuvem e no aparelho.
4a. Sem conta e offline: "Apagar todos os dados deste aparelho" → dupla confirmação → app volta ao
    onboarding com banco vazio (FR-035a).
5. Inspecionar o arquivo do banco no aparelho → ilegível sem a chave (SQLCipher).

## 9. Acessibilidade (SC-009)

Accessibility Scanner em todas as telas; TalkBack lê gráficos e valores; fonte do sistema em 200% sem
cortes; temas claro e escuro.
