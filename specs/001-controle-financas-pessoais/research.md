# Research: Controle de Finanças Pessoais (ContaCerta v1)

**Fase 0 do plano** — decisões técnicas que o Technical Context deixava em aberto. Formato: Decisão,
Racional, Alternativas consideradas. Nenhum item fica como NEEDS CLARIFICATION.

## R1. Modularização e garantia do domínio puro

- **Decisão**: três módulos Gradle: `:domain` (plugin `kotlin("jvm")`), `:data` (Android library) e
  `:app` (Android application). `:domain` não tem acesso ao Android SDK.
- **Racional**: o Princípio IV exige domínio sem Android; um módulo JVM torna isso uma regra do build,
  não uma convenção. Os testes do domínio rodam na JVM em segundos (TDD do Princípio III).
- **Alternativas**: módulo único com pacotes (sem garantia de dependência); modularização por feature
  (`:feature:lancamentos`…) — mais builds e wiring sem benefício para um app deste tamanho (VII).

## R2. Representação de dinheiro e datas

- **Decisão**: `@JvmInline value class Money(val cents: Long)` com soma/subtração exatas; parsing e
  formatação pt-BR em `MoedaBr` (aceita `R$ 1.234,56`, `1234,56`, `1.234`, `-10,5`, números do
  Excel). Datas: `kotlinx.datetime.LocalDate`, persistidas como `epochDay` (`Int`) no Room e `date`
  no PostgreSQL. Percentuais (50/30/20) calculados em inteiros (basis points: `cents * 10000 / receitas`)
  e arredondados só na exibição (HALF_UP para 1 casa).
- **Racional**: Princípio II; o limite da spec (R$ 999.999.999,99 = 99.999.999.999 centavos) cabe com
  folga em `Long`, inclusive somando 100.000 lançamentos. `epochDay` elimina fuso.
- **Alternativas**: `BigDecimal` (correto, mas mais lento e verboso em agregações SQL);
  `Double` (proibido pela constituição).
- **Números do Excel**: células numéricas chegam como `double`; converter com
  `BigDecimal(valor.toString()).setScale(2, HALF_UP)` → centavos, nunca multiplicando o `double`.

## R3. Banco local criptografado

- **Decisão**: Room sobre **SQLCipher for Android** (`net.zetetic:sqlcipher-android`, via
  `SupportOpenHelperFactory`). Chave de 32 bytes aleatória, gerada na primeira abertura, guardada
  cifrada (AES-GCM) com uma chave do **Android Keystore** e armazenada em arquivo privado.
- **Racional**: FR-032 e Princípio I exigem criptografia em repouso; SQLCipher é a opção madura e
  compatível com Room, migrações e `MigrationTestHelper`. Custo de desempenho (~5–15%) cabe nas metas.
- **Alternativas**: criptografia por campo (quebra filtros e agregações em SQL); confiar apenas na
  criptografia de disco do Android (não atende "armazenados criptografados" de forma verificável);
  Jetpack Security `EncryptedFile` (descontinuado e não serve para SQLite).
- **Busca sem acentos**: coluna `descricao_norm` (minúsculas, sem acentos via `Normalizer` NFD,
  espaços colapsados) indexada; filtro com `LIKE '%termo%'`. Com 10.000–100.000 linhas, a consulta
  fica bem abaixo de 300 ms. FTS4 descartado (não faz busca por substring no meio da palavra e
  aumenta o banco).

## R4. Leitura de planilhas (.xlsx, .xls, .csv)

- **Decisão**:
  - **.xlsx**: leitor próprio em streaming: `ZipInputStream` + `XmlPullParser` (nativo do Android)
    lendo `workbook.xml`, `sharedStrings.xml`, `styles.xml` (para reconhecer formatos de data) e cada
    `sheetN.xml` linha a linha.
  - **.xls** (BIFF8): **Apache POI, só o módulo `poi` (HSSF)**, sem `poi-ooxml`.
  - **.csv**: leitor próprio com detecção de separador (`;`, `,`, tab) pela primeira linha, BOM
    UTF-8, aspas RFC 4180; fallback de codificação para Windows-1252 quando não for UTF-8 válido.
  - Tudo roda em `Dispatchers.IO`, emite progresso por linha e verifica cancelamento.
- **Racional**: `poi-ooxml` é grande e depende de StAX/`java.awt`, que não existem no Android;
  `fastexcel-reader` também depende de StAX. O formato da planilha "Finanças Pessoal" é simples
  (valores e strings), e um leitor em streaming mantém memória constante para ≥ 50.000 linhas (edge
  case da spec). HSSF é o único caminho realista para .xls e funciona no Android.
- **Alternativas**: POI completo (pesado, incompatível); converter .xls no servidor (viola o
  offline-first e o Princípio I); não suportar .xls (fere FR-022).
- **Registro**: ADR 0003.

## R5. Exportação CSV e XLSX

- **Decisão**: CSV próprio (`;`, UTF-8 com BOM, CRLF, aspas quando necessário, datas `dd/MM/yyyy`,
  valores `1234,56` sem símbolo nem separador de milhar). XLSX com escritor mínimo próprio (ZIP com
  `[Content_Types].xml`, `workbook.xml`, `styles.xml` com formato de data e de número, `sheet1.xml` com
  células numéricas e `inlineStr`). Entrega pelo Storage Access Framework (`CreateDocument`) ou
  `ShareSheet` via `FileProvider`.
- **Racional**: SC-004 (abrir no Excel pt-BR sem ajustes) pede `;` + BOM; valores sem milhar evitam
  que o Excel interprete errado. O XLSX mínimo tem menos de 300 linhas de código e evita POI-OOXML.
- **Alternativas**: biblioteca `fastexcel` (writer) — exige `java.util.zip` com recursos ok, mas
  adiciona dependência para algo pequeno; descartada por VII.

## R6. Nuvem, autenticação e Edge Function

- **Decisão**: **Supabase** (PostgreSQL + Auth + RLS) via **supabase-kt** (módulos `auth-kt` e
  `postgrest-kt`, engine Ktor OkHttp).
  - **E-mail**: `signInWith(OTP)` com código de 6 dígitos (template de e-mail sem link), **expiração
    de 10 minutos**, reenvio permitido após 60 s (limite padrão do Supabase). O app trata código
    errado/expirado com mensagem e continua funcionando localmente (FR-028).
  - **Google**: Credential Manager (`GetGoogleIdOption`) → ID token com nonce → `signInWith(IDToken)`.
  - **Sessão**: tokens persistidos pelo supabase-kt em armazenamento cifrado (`SessionManager`
    próprio sobre o arquivo cifrado com a chave do Keystore); sessão expirada só marca a sincronização
    como "Erro — entre novamente" sem bloquear o uso (edge case).
  - **Exclusão de conta**: Edge Function `delete-account` (precisa da service role para apagar o
    usuário do Auth); apaga as linhas do usuário em cascata. Contrato em
    [contracts/edge-functions.md](contracts/edge-functions.md).
- **Racional**: ADR 0002 (proposto) e a constituição já apontam Supabase; SQL relacional facilita
  constraints de unicidade (FR-030a) e RLS (FR-032). Código OTP evita deep links (Clarifications).
- **Alternativas**: Firebase (NoSQL, sem unicidade declarativa, custo por leitura); backend próprio
  (custo e superfície de segurança).
- **Expiração do código**: 10 min (era o último ponto em aberto da clarificação); equilibra
  segurança e o tempo para trocar de app e copiar o código.

## R7. Protocolo de sincronização

- **Decisão** (detalhe em [contracts/sync-protocol.md](contracts/sync-protocol.md)):
  - IDs UUID v4 gerados no aparelho; cada registro tem `updated_at` (ms, relógio do aparelho que
    editou), `deleted_at` (exclusão lógica/tombstone) e, localmente, `dirty` (pendente de envio).
  - O servidor atribui `revision` (`bigint` de uma sequence, por trigger em todo insert/update); o
    pull usa cursor `revision > último_visto` por tabela — imune a relógios errados.
  - **Conflito**: "última alteração vence" por registro, comparando `updated_at`; empate desempata pelo
    `device_id` maior. O upsert no servidor é condicional (trigger rejeita silenciosamente se o
    `updated_at` recebido for menor que o atual), e o pull seguinte corrige o aparelho perdedor.
  - **Tombstones** nunca são removidos na v1 (custo desprezível no uso individual) → exclusões não
    ressuscitam (FR-030).
  - **Ordem**: push de cadastros (grupos → contas → categorias → subcategorias) → resolução de
    mesclas → push de lançamentos → configurações → pull de tudo.
  - **Mescla por nome (FR-030a)**: unique `(user_id, nome_norm)` (e `(categoria_id, nome_norm)` para
    subcategorias) **só entre registros não excluídos**. Se o push de um cadastro novo violar a
    unicidade, o aparelho baixa o registro existente, **reaponta localmente** todos os lançamentos (e
    categorias/subcategorias filhas) para o id do servidor e apaga o registro local sem criar
    tombstone (ele nunca existiu na nuvem). Atributos do registro local não sobrescrevem os da nuvem.
    Essa regra cobre: primeiro login com dados locais, lista sugerida carregada em dois aparelhos e
    restauração no modo "mesclar".
  - **Pares de transferência**: os dois lados são enviados no mesmo lote; o pull aplica pares
    atomicamente (transação Room) e, se um lado chegar sem o outro, o lado fica oculto da lista até o
    par completar (evita "um lado sozinho" — FR-001a).
  - **Agendamento**: `WorkManager` — trabalho único `sync` com restrição de rede, disparado a cada
    gravação (debounce de 5 s) + periódico de 15 min + manual (FR-031). Para SC-006 (≤ 1 min),
    ao abrir ou voltar ao app roda um ciclo completo imediato e, enquanto o app está em primeiro plano,
    um coletor faz pull a cada 30 s (Realtime descartado em R7b). Em segundo plano vale o periódico de
    15 min, conforme o SC-006.
  - **Estados exibidos**: Sincronizado / Sincronizando… / Pendente (há `dirty` e sem rede) / Erro.
- **Racional**: protocolo simples, testável e suficiente para um único usuário com poucos aparelhos
  (Assumptions); cursor por `revision` evita perder alterações por relógio.
- **Alternativas**: CRDTs/merge por campo (complexo demais para v1, VII); PowerSync/ElectricSQL
  (dependência e serviço extra); Firestore offline (ver R6).
- **R7b. Realtime**: Supabase Realtime daria propagação em segundos, mas mantém WebSocket aberto e
  adiciona outra dependência; o polling em primeiro plano já cumpre o SC-006. Pode entrar depois.

## R8. Backup completo (FR-025, FR-025a)

- **Decisão**: arquivo `.contacerta` = ZIP contendo `manifest.json` (versão do formato, versão do
  esquema, data, contagens, `cifrado: bool`) e `data.json` (todas as entidades sincronizáveis +
  configurações). Com senha: `data.json` é cifrado com **AES-256-GCM**; chave derivada por
  **PBKDF2-HMAC-SHA256, 600.000 iterações**, salt aleatório de 16 bytes, nonce de 12 bytes (parâmetros
  no manifesto). Restauração valida tudo antes de tocar no banco e aplica em uma única transação.
  Modo "substituir tudo" marca como excluídos (tombstones) os registros atuais que não estão no backup;
  modo "mesclar" usa a mesma chave de duplicidade da importação e a mescla por nome (R7).
- **Racional**: AES-GCM detecta senha errada/arquivo adulterado (falha de autenticação → nada é
  alterado). PBKDF2 está disponível em todas as APIs ≥ 26 sem dependência extra; 600k iterações segue
  a recomendação OWASP atual para PBKDF2-SHA256.
- **Alternativas**: Argon2 (melhor, mas exige biblioteca nativa); cópia do arquivo SQLCipher (atrela o
  backup à versão do esquema e à chave do aparelho); senha obrigatória (rejeitada na clarificação).
- **Registro**: ADR 0004. Formato em [contracts/backup-format.md](contracts/backup-format.md).

## R9. Bloqueio do app e privacidade na tela

- **Decisão**: `BiometricPrompt` com `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (API 30+; em 26–29,
  `BIOMETRIC_WEAK` + `setDeviceCredentialAllowed`). Bloqueio controlado por `ProcessLifecycleOwner`:
  ao ir para segundo plano grava o instante; ao voltar, exige desbloqueio se passou o tempo escolhido
  (imediatamente/30 s/1 min padrão/5 min/15 min) ou se o processo foi recriado. Miniatura nos
  recentes: `setRecentsScreenshotEnabled(false)` na API 33+; `FLAG_SECURE` nas APIs 26–32.
  "Ocultar valores": estado global em DataStore aplicado pelo componente de valor monetário, que mostra
  `R$ ••••` e revela ao toque.
- **Racional**: FR-033/FR-034; `FLAG_SECURE` só onde não há API melhor, para não bloquear capturas de
  tela pedidas pelo usuário nas versões novas.
- **Alternativas**: PIN próprio (mais código e menos seguro que o bloqueio do sistema).

## R10. Gráficos e acessibilidade

- **Decisão**: barras mensais e rosca desenhadas com Compose `Canvas`, com `semantics` descrevendo
  cada série ("Março: receitas R$ X, despesas R$ Y") e tabela/lista equivalente sempre visível
  (ranking das 8 categorias). Paleta de categorias validada para contraste AA nos temas claro e escuro.
- **Racional**: dois gráficos simples; bibliotecas (Vico, MPAndroidChart) não fazem rosca em Compose
  ou trazem View-system, e a acessibilidade fica mais difícil de controlar (Princípio V, VII).
- **Alternativas**: Vico (sem rosca), MPAndroidChart (Views, acessibilidade fraca).

## R11. Desempenho das telas

- **Decisão**: agregações (resumo do período, por conta, por categoria, mensal) em SQL com `SUM` sobre
  colunas de centavos e índices `(deleted_at, data)`, `(conta_id, data)`, `(categoria_id, data)`;
  a regra de "é transferência" é materializada na coluna `eh_transferencia` no momento da gravação
  (calculada por `TransferenciaRule` do domínio) para que as somas não dependam de joins.
  Lista com `Paging 3` + `LazyColumn` com cabeçalhos por dia. Baseline Profile para abertura a frio.
- **Racional**: SC-005 com 10.000 lançamentos; `eh_transferencia` mantém a regra no domínio (II) e
  evita recálculo em cada consulta. Quando o tipo da categoria muda, os lançamentos dela são
  recalculados em lote.
- **Verificação**: testes de domínio comparam os agregados SQL com o cálculo em memória do domínio
  para o mesmo conjunto (garante que o SQL não diverge da regra).

## R12. Fidelidade ao protótipo (SC-002)

- **Decisão**: criar fixtures "golden": um conjunto de lançamentos (planilha de teste) e os números
  produzidos pelo protótipo HTML de referência para vários períodos (JSON em
  `domain/src/test/resources/golden/`). Testes do domínio exigem igualdade ao centavo.
- **Protótipo**: está em `docs/referencia/financas-pessoal.html` (adicionado em 2026-12-04). As
  fórmulas conferidas no código dele e as divergências decididas (D1: Entrada/Saída em categoria de
  transferência; D2: transferência pelo tipo da categoria; D3: saldo atual; D4: sem "mês de todos os anos") estão em
  `docs/referencia/README.md`. Os números golden são gerados pelo protótipo e ajustados só nos casos
  D1/D2; para dados sem esses casos, a igualdade é exata.
- **Sem dados de exemplo**: a planilha de teste fica só em `src/test` e nunca é empacotada no app
  (FR-026).

## R13. Observabilidade sem vazar dados

- **Decisão**: sem Crashlytics/analytics na v1. Logs via `Timber` só em debug; em release, uma árvore
  que registra apenas tipo de erro e tela, nunca descrição, valores, nomes de contas ou e-mail. Falhas
  de sync guardam código de erro e horário na tabela local `sync_log` (últimos 50), exibidos em
  "Conta e sincronização" para suporte. Métricas de estabilidade vêm do Android Vitals do Play Console.
- **Racional**: FR-036 e Princípio I.
- **Alternativas**: Sentry/Crashlytics com scrubbing (risco residual de vazar dados em mensagens de
  exceção; adiado).

## R14. CI e qualidade

- **Decisão**: manter os workflows existentes em `.github/workflows/` e adicionar, quando o código
  surgir: `./gradlew ktlintCheck detekt lint testDebugUnitTest koverVerify assembleDebug
  bundleRelease`; job separado com `supabase start` para testes de RLS (pgTAP) e de sincronização;
  testes instrumentados (migração Room, SQLCipher, UI) em emulador (ver R15: android-emulator-runner).
- **Racional**: quality gates da constituição.

## R15. Ajustes feitos durante a implementação (Fases 1 e 2, US1 a US8 e acabamento)

Registro dos pontos em que a implementação precisou divergir do plano original, com o motivo.

| Item | Plano | Implementado | Motivo |
| --- | --- | --- | --- |
| Kotlin | 2.x (última) | 2.4.21 | Hilt 2.61 (última estável) ainda não lê metadados do Kotlin 2.5 (`hiltJavaCompile` falha). Subir para 2.5 quando o Hilt suportar. |
| JVM | toolchain 17 | bytecode 17, sem toolchain; JDK 21 para rodar o build | O Robolectric só simula os SDKs Android recentes com Java 21; o bytecode do app continua alvo 17. CI e Release usam JDK 21. |
| compileSdk | 36 | 37.1 (`release(37) { minorApiLevel = 1 }`) | Compose Foundation 1.13 exige compilar contra a API 37.1. `targetSdk` continua 36. |
| Injeção de dados | `DatabaseModule` + `RepositoryModule` (T032) | um único `DataModule` | Menos arquivos para o mesmo conteúdo; os testes instrumentados substituem só ele (`@TestInstallIn`). |
| Caminho do projeto | — | `android.overridePathCheck=true` em `gradle.properties` | O caminho local contém "é"; o AGP recusa caminhos não ASCII sem essa opção, e o build foi verificado com ela. |
| Unicidade por nome | índice único parcial no SQLite | verificação no repositório, dentro de transação | O Room não declara índices parciais (`WHERE deleted_at IS NULL`); a nuvem mantém o índice único parcial (contracts/supabase-schema.sql). |
| Grupo padrão da lista sugerida | não definido na spec | só nos casos inequívocos (ver `ListaSugerida`) | Protótipo e spec não definem; categorias ambíguas (ex.: Cartão de Crédito, Saques) ficam sem grupo padrão. |
| Lançamento `MISTO` | — | não abre no formulário (só pode ser excluído) | O formulário só representa um valor por lançamento; editar perderia a entrada ou a saída. |
| Tela inicial | Visão geral | Visão geral (desde a US2) | Durante a US1 a tela inicial foi Lançamentos; a US2 entregou a Visão geral e passou a ser o `startDestination`. |
| CI: testes instrumentados | emulador gerenciado pelo Gradle (R14) | job `android-instrumentado` com `reactivecircus/android-emulator-runner` (API 34, x86_64) rodando `connectedDebugAndroidTest`; localmente, `speckit-verify` roda os instrumentados se houver aparelho/emulador | Sem configuração extra de Gradle Managed Devices; o runner é o caminho padrão no GitHub Actions. |
| CI: screenshots | — | `verifyRoborazziDebug` no job `android`, com tolerância de 1% (anti-aliasing de fontes difere entre Windows e Linux) | Princípio III: regressões visuais são pegas pelo CI. |
| Linhas de código | 120 colunas | 140 colunas (padrão do `ktlint_official`) | Com 120, o formatador quebrava expressões no meio e piorava a leitura. |
| `hiltViewModel` | `androidx.hilt:hilt-navigation-compose` | `androidx.hilt:hilt-lifecycle-viewmodel-compose` | A função mudou de pacote; a antiga está obsoleta. |
| Fonte ampliada | — | rótulos curtos (barra de navegação, meses, indicadores) com `TextAutoSize`; legendas e rankings com nome e valor em linhas separadas | Verificado com screenshot em 200% num aparelho de 360dp (FR-037). |
| Testes da lista paginada | `asSnapshot()` sobre o fluxo do ViewModel | `flowOf(fluxo.first()).asSnapshot()` | O `asSnapshot()` espera o fluxo de origem terminar; os fluxos do ViewModel são infinitos. |
| Leitura de .xlsx | `ZipInputStream` | `ZipFile` sobre uma cópia no cache | `sharedStrings.xml` e `styles.xml` podem vir depois das abas no ZIP (ADR 0003). |
| Apache POI | versão não definida | 5.5.1 | Linha 5.x: bytecode Java 8, a mais usada no Android (ADR 0003). |
| Fixtures da importação (T084) | `scripts/gerar-fixtures.kts` | `scripts/gerar-fixtures.mjs` (SheetJS do protótipo) + `scripts/converter-fixtures-excel.ps1` (salva .xlsx e .xls pelo próprio Excel, sem dados pessoais) | O Node já gera o golden test; o .xls (BIFF8) só pode ser gravado por um programa real, e o SheetJS do protótipo não grava .xls. Planilhas de 10.000 e 50.000 linhas são geradas pelos testes em tempo de execução. |
| Onde fica a importação | não definido | aba "Mais" → "Importar planilha" | É a aba de funções de apoio (backup, segurança e nuvem chegam nas próximas histórias). |
| "Substituir tudo" | — | exclui todos os lançamentos (como exclusões sincronizáveis) e mantém os cadastros | A spec fala em substituir lançamentos; contas e categorias continuam em uso por outros aparelhos. |
| Descrição vazia na importação | — | "(sem descrição)" | Mesmo comportamento do protótipo; a linha não é perdida. |
| Gestão de categorias e grupos | não definido | telas em Mais → "Categorias e subcategorias" e "Grupos e regra 50/30/20"; contas na aba Contas | A aba Categorias da barra inferior é a da regra 50/30/20 (US6). As rotas usam o prefixo `cadastros/` para não colidir com a rota da aba. |
| Mudança do tipo da categoria | — | recalcula `eh_transferencia` e o tipo (L1) dos lançamentos sem marcá-los para sincronizar | São campos derivados; cada aparelho recalcula ao receber a categoria (US7). |
| Ordem manual das contas | ordenação manual (data-model `Conta.ordem`) | modo "Reordenar contas" na aba Contas (arrastar pela alça ou setas subir/descer); contas novas vão para o fim e as arquivadas ficam depois das ativas | Feito em 2026-12-07, depois do acabamento. As setas são a alternativa acessível ao arrastar (FR-037). |
| Card de conta → lista filtrada | — | `NavegacaoLista` (singleton) leva o pedido; a lista aplica `FiltroLancamentos(contaId)` e o marca como atendido | A aba Lançamentos mantém o próprio estado; um argumento de rota quebraria a detecção das abas da barra inferior. |
| Faixa Futuro da regra 50/30/20 | grupo "Futuro financeiro" | grupos com faixa FUTURO | O protótipo reconhece a faixa pelo nome do grupo; o app usa a faixa configurável de cada grupo (FR-015). Com a lista sugerida o resultado é o mesmo, conferido pelo golden. |
| Migração da nuvem (T137) | `supabase/migrations/0001_esquema_inicial.sql` | `supabase/migrations/20261205000001_esquema_inicial.sql` | A CLI do Supabase só aplica migrações com prefixo de data e hora. |
| Teste de convergência (T134) | source set `syncIntegrationTest` | arquivo em `data/src/syncIntegrationTest/kotlin`, somado aos testes de JVM só quando a tarefa `:data:syncIntegrationTest` é pedida, que lê as chaves de `npx supabase status -o env` | O AGP não oferece source sets de teste extras no módulo Android; assim o teste fica fora do build normal e as chaves locais nunca vão para o repositório. O aparelho A entra pelo código lido no Mailpit e o B por senha criada pela API admin. |
| Pull em primeiro plano | `OneTimeWork` | `SyncScheduler.emPrimeiroPlano()` chama o `SyncEngine` direto enquanto a Activity está `STARTED` e acompanha a sessão (começa logo após o login) | Menor latência que agendar trabalhos a cada 30 s; o WorkManager continua para segundo plano, gravação e "Sincronizar agora". |
| WorkManager com Hilt | — | `ContaCertaApp` implementa `Configuration.Provider` (`HiltWorkerFactory`) e o inicializador padrão é removido do manifesto; testes de JVM usam `android.app.Application` (`robolectric.properties`) | O `SyncWorker` recebe dependências do Hilt; os testes de tela não precisam do Keystore nem dos gatilhos. |
| Sessão da nuvem | arquivo cifrado com a chave do Keystore | `SessaoCifrada` (`SessionManager`) + `CifraKeystore` compartilhada com o `KeyManager`; `MemoryCodeVerifierCache` | OTP e ID token não usam PKCE; assim nada além da sessão cifrada é gravado. |
| Sair apagando dados | banco recriado vazio | `clearAllTables()` e volta à primeira abertura | Mesmo efeito, sem fechar e reabrir o banco injetado. |
| Supabase local no emulador | — | `network_security_config` do build debug libera HTTP só para `10.0.2.2` e `localhost` | O release continua só com TLS (Princípio I). |
| Instantes no backup | epoch ms | ISO-8601 UTC com ms (mesmo JSON da sincronização, `CodecSync`) | Um único codificador para nuvem e backup; o contrato foi atualizado. |
| Exclusão de conta (T159) | apagar as linhas tabela por tabela e depois o usuário | `DELETE /auth/v1/admin/users/{id}` com a service role; as linhas saem por `on delete cascade` (referências entre tabelas são deferrable) | Mesmo resultado numa única transação, sem SQL extra; a função não tem dependências (só `fetch`). |
| Teste da Edge Function (T151) | Deno | `node --test` (Node 26 executa TypeScript) contra o Supabase local | Deno não está instalado no ambiente; o teste usa só `node:test`, `fetch` e as chaves de `npx supabase status`. |
| Bloqueio nas APIs 26–29 | biometria forte ou credencial | biometria fraca ou credencial | A combinação `BIOMETRIC_STRONG` + `DEVICE_CREDENTIAL` não é suportada nas APIs 28–29. |
| Tela de bloqueio | substituir o conteúdo | camada opaca por cima, com o app composto por baixo e sem semântica | Substituir o conteúdo descartava a navegação: após desbloquear, o usuário voltava à tela inicial (achado do `SegurancaFluxoTest`). |
| Ocultar valores (T156) | novo componente | o `ValorMonetario` existente (desde a US2) + controle na tela de Segurança | Já mascarava `R$ ••••` com toque para revelar. |
| Restauração do backup pela interface | — | o seletor de arquivos não é automatizado no teste instrumentado; ida e volta, senha e modos ficam no `BackupRestauracaoTest` | O seletor do sistema fica fora do processo do app. |
| Dados para o Macrobenchmark (T165) | planilha de teste grande | `SemeadorBenchmark` (receiver só no source set `benchmarkRelease`, protegido pela permissão `DUMP`) grava 10.000 lançamentos numa transação | O Macrobenchmark roda em outro processo e não alcança o banco; o seletor de arquivos do sistema é frágil para automação. O semeador nunca entra no APK publicado, então não é "dado de exemplo" (decisão de 2026-12-04). |
| Assinatura do build release sem a chave de produção | sem assinatura | chave de debug | O `benchmarkRelease` herda a assinatura do release e precisa ser instalável; releases publicados continuam com a chave "producao". |
| Acessibilidade (T166) | Accessibility Scanner manual | `AcessibilidadeTest` com `enableAccessibilityChecks()` (Accessibility Test Framework) percorrendo as telas principais | Verificação repetível no CI; a leitura real com TalkBack continua no roteiro manual. |
| Aba Mais (T167) | lista simples | seções (Conta e proteção, Cadastros e metas, Planilhas) + Sobre; "Exportar" abre o menu da lista de Lançamentos | A exportação usa a lista filtrada (FR-024), que fica na aba Lançamentos; `NavegacaoLista` leva o pedido. |
| Alertas com "Ocultar valores" | — | valores em reais trocados por `R$ ••••` no texto | FR-034 vale também para os textos dos alertas. |
