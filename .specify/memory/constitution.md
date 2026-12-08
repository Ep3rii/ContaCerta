<!--
Sync Impact Report
- Version change: 1.2.0 → 1.3.0 (2026-12-08)
- Princípio VIII adicionado (Código Limpo), pedido pelo mantenedor em 2026-12-08.
- Migração: spec 004 corrige o código existente em PRs pequenos; até lá, os arquivos fora da regra ficam numa
  lista que só pode diminuir.
- Version change anterior: 1.1.0 → 1.2.0 (2026-12-08)
- Princípio I ampliado: regra para a sincronização por arquivo na nuvem da própria pessoa, decidida pelo
  mantenedor em 2026-12-07. A regra de isolamento por registro continua valendo enquanto o código do
  Supabase existir.
- Version change anterior: 1.0.0 → 1.1.0 (2026-12-06)
- Seção alterada: Fluxo de Desenvolvimento e Qualidade — "Merge" e "Dependências": o auto-merge do
  GitHub foi desativado (o CI completo em todo PR atrasava a integração); o merge por squash passa a ser
  feito pelo mantenedor ou pelo agente, sempre depois do `ci-ok` verde.
- Migração: auto-pr.yml e release.yml deixam de ligar o auto-merge; dependabot-automerge.yml removido;
  docs/processo e scripts/setup-github.ps1 atualizados.
- Versão anterior: (template) → 1.0.0
- Princípios definidos: I–VII (todos novos)
- Seções adicionadas: Restrições Técnicas e de Plataforma; Fluxo de Desenvolvimento e Qualidade; Governance
- Seções removidas: nenhuma
- Templates dependentes: plan/spec/tasks leem esta constituição em tempo de execução (sem alteração)
- TODOs: nenhum
-->

# ContaCerta Constitution

## Core Principles

### I. Dados do Usuário em Primeiro Lugar (Offline-First e Privacidade)

- O app MUST funcionar integralmente sem internet: criar, editar, excluir, filtrar e
  consultar lançamentos nunca dependem de rede.
- O banco local é a fonte de verdade do aparelho; a nuvem é réplica sincronizada.
- Dados financeiros MUST ser armazenados criptografados em repouso no aparelho e
  trafegar apenas via TLS.
- Na nuvem, cada registro MUST ser isolado por usuário (row-level security); nenhum
  usuário pode ler ou escrever dados de outro.
- Quando a nuvem é um arquivo no serviço escolhido pela própria pessoa (spec 002), todo o
  conteúdo financeiro MUST ser cifrado no aparelho, com uma senha que só ela conhece,
  antes de ser gravado; o app MUST NOT depender de servidor do mantenedor.
- É PROIBIDO enviar dados financeiros a serviços de analytics, logs ou terceiros.
  Logs e relatórios de erro MUST omitir descrições e valores.
- O usuário MUST poder exportar todos os seus dados e excluir a conta (local + nuvem).

**Racional**: finanças pessoais são dados sensíveis; o app precisa ser confiável mesmo
sem sinal e respeitar a LGPD.

### II. Precisão Monetária (NÃO NEGOCIÁVEL)

- Valores monetários MUST ser representados como inteiros em centavos (BRL). Ponto
  flutuante é PROIBIDO em cálculos, persistência e sincronização de dinheiro.
- Toda formatação/parsing de moeda e data MUST usar a localidade pt-BR
  (`R$ 1.234,56`, `dd/mm/aaaa`).
- Regras de negócio (resultado, transferências fora do resultado, regra 50/30/20,
  alertas) MUST viver em uma camada de domínio pura, sem dependência de UI ou banco.

**Racional**: um centavo errado destrói a confiança em um app financeiro.

### III. Testes Primeiro (NÃO NEGOCIÁVEL)

- Toda regra de domínio MUST ter testes unitários escritos antes da implementação
  (Red → Green → Refactor).
- Cobertura mínima: 90% na camada de domínio, 70% no projeto como um todo.
- Importação/exportação MUST ter testes com arquivos de exemplo (fixtures) reais.
- Sincronização MUST ter testes de integração cobrindo conflito, reenvio e exclusão.
- Telas principais MUST ter testes de UI Compose e de screenshot para os estados vazio,
  carregado e erro.

**Racional**: os cálculos são o produto; regressões precisam ser pegas pelo CI, não
pelo usuário.

### IV. Android Nativo com Arquitetura Limpa

- O app MUST ser Android nativo, escrito em Kotlin com Jetpack Compose (Material 3).
  Outras plataformas estão fora do escopo.
- Arquitetura em camadas recomendada pelo Android: `domain` (regras puras em Kotlin,
  sem dependência do Android SDK) → `data` (repositórios, banco local, sincronização)
  → `ui` (Compose + ViewModel, estado unidirecional). Dependências apontam só para
  dentro.
- Estado de UI MUST ser imutável e exposto via `StateFlow`; efeitos colaterais ficam
  nos ViewModels/casos de uso, nunca nos composables.

**Racional**: melhor desempenho, integração e manutenção no ecossistema Android.

### V. Experiência Acessível em Português

- Toda a interface MUST estar em português do Brasil, com textos claros e não técnicos.
- Alvos de toque ≥ 48dp, contraste WCAG 2.1 AA, suporte ao TalkBack e à fonte
  ampliada do sistema.
- Tema claro e escuro MUST ser suportados (cores dinâmicas do Material You opcionais).
- Toda ação destrutiva MUST pedir confirmação; toda ação relevante MUST dar feedback.

**Racional**: o app é usado diariamente, por qualquer pessoa, em qualquer contexto.

### VI. Documentação Detalhada e Descritiva

- Toda feature MUST ter `spec.md`, `plan.md` e `tasks.md` (spec-kit) antes do código.
- Decisões arquiteturais MUST ser registradas como ADR em `docs/adr/`.
- APIs públicas da camada de domínio e de dados MUST ter comentários de documentação.
- README, CHANGELOG (gerado a partir de Conventional Commits) e guias em `docs/`
  MUST ser atualizados no mesmo PR que altera o comportamento descrito.
- Descrições de PR MUST seguir o template do repositório (o quê, por quê, como testar,
  capturas de tela quando houver UI).

**Racional**: o projeto é guiado por especificação; documentação desatualizada é um bug.

### VII. Simplicidade e Escopo Controlado

- Implementar apenas o que está na spec aprovada (YAGNI).
- Novas dependências MUST ser justificadas no PR (licença, manutenção, tamanho).
- Complexidade adicional MUST ser justificada na seção "Complexity Tracking" do plano.

**Racional**: menos código, menos bugs, entregas menores e mais frequentes.

### VIII. Código Limpo

1. **Tamanho**: arquivos de até 300 linhas (ideal: 200). Funções curtas, com um objetivo claro.
2. **Responsabilidade única**: cada classe, interface, objeto ou enum de primeiro nível fica no próprio arquivo, com o
   mesmo nome. Tipos aninhados são permitidos quando só fazem sentido dentro do tipo que os contém.
3. **Nomes**: específicos e fáceis de achar numa busca. Evitar `data`, `helper`, `utils`, `handle`, `temp` e
   abreviações ambíguas. `data` é aceito com o sentido de dia do calendário, e na camada `data` do Princípio IV.
4. **Comentários**: explicam o porquê, nunca repetem o código. A documentação exigida pelo Princípio VI acrescenta
   regra, unidade ou restrição.
5. **Tipos explícitos** em parâmetros, retornos e estruturas públicas. `Any` e inferência obscura MUST NOT aparecer
   nas bordas das camadas.
6. **Sem repetição** de regra ou comportamento, e sem abstração para um caso único.
7. **TDD** em funções novas e correções: teste falhando pelo motivo esperado, código mínimo, refatoração. Amplia o
   Princípio III, que trata das regras de domínio.
8. **Pastas previsíveis**: por camada e, dentro dela, por assunto.
9. **Injeção de dependência**: banco, rede, arquivos, relógio e log chegam por parâmetro ou construtor.
   O Timber é a exceção: é a fachada de log, e quem decide o destino é a árvore instalada na abertura do app.
10. **Até 2 níveis de aninhamento** de controle (`if`, `when`, laços, `try`), com retorno antecipado. A árvore de
    composables é layout, e não conta.
11. **Erros com contexto**: o que falhou, o valor recebido e o esperado. Valores financeiros, senhas, chaves e textos
    digitados pela pessoa MUST NOT entrar na mensagem.
12. **Formatação** do ktlint e regras do detekt, sem exceção silenciosa.
13. **Logs estruturados**: nome do evento e campos `chave=valor`. MUST NOT registrar segredos nem dados da pessoa
    (Princípio I).

**Racional**: código fácil de achar, ler e testar muda com menos risco.

## Restrições Técnicas e de Plataforma

- **Linguagem/Framework**: Kotlin, Jetpack Compose, Material 3, Coroutines/Flow.
- **Plataforma**: somente Android — minSdk 26 (Android 8.0), targetSdk = API estável
  mais recente exigida pela Google Play.
- **Build**: Gradle (Kotlin DSL) com version catalog (`libs.versions.toml`).
- **Injeção de dependência**: Hilt.
- **Persistência local**: Room (SQLite) com migrações versionadas e testadas;
  criptografia em repouso (SQLCipher ou equivalente); preferências em DataStore.
- **Sincronização em segundo plano**: WorkManager.
- **Nuvem**: backend gerenciado com autenticação, PostgreSQL e row-level security
  (referência: Supabase via SDK Kotlin). Segredos nunca são versionados; usar
  `local.properties`/variáveis de ambiente e GitHub Secrets.
- **Importação/Exportação**: XLSX, XLS e CSV (`;` + UTF-8 com BOM) compatíveis com o
  modelo de planilha atual "Finanças Pessoal".
- **Desempenho**: abertura a frio < 2 s em aparelho intermediário; listas com 10.000
  lançamentos rolam a 60 fps; filtros respondem em < 300 ms.
- **Análise estática**: ktlint (formatação), detekt e Android Lint sem erros.

## Fluxo de Desenvolvimento e Qualidade

- **Branches**: `main` é protegida e sempre publicável. Cada feature usa a branch
  criada pelo spec-kit (`NNN-nome-da-feature`); correções usam `fix/<descricao>`.
- **Commits**: Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`,
  `chore:`, `ci:`), validados no CI.
- **Pull Requests**: todo código entra via PR. Ao fazer push de uma branch de feature,
  a automação abre (ou atualiza) o PR com o template preenchido e rótulos automáticos.
- **Quality gates obrigatórios** (status checks exigidos na `main`):
  1. Lint de commits e título do PR (Conventional Commits).
  2. ktlint, detekt e Android Lint.
  3. Testes unitários (JVM), de UI/instrumentados e de migração do Room, com
     cobertura mínima (Princípio III) medida pelo Kover.
  4. Build `assembleDebug` e `bundleRelease` (sem assinatura de produção).
  5. Verificação de documentação: PR que altera `app/src/main` sem alterar `docs/`,
     `specs/` ou `CHANGELOG` recebe aviso; mudanças de comportamento sem doc falham.
- **Merge**: sem auto-merge do GitHub. O PR é integrado por *squash* pelo mantenedor ou pelo
  agente (autorizado a integrar sozinho cada implementação bem-sucedida), sempre depois do `ci-ok`
  verde e sem conversas pendentes. Branch apagada após merge.
- **Releases**: versão semântica gerada automaticamente a partir dos commits
  (release-please), com CHANGELOG e artefatos anexados à release.
- **Dependências**: Dependabot semanal para Gradle e GitHub Actions; cada PR é integrado
  manualmente depois do CI verde (majors exigem conferência das notas de versão).

## Governance

- Esta constituição prevalece sobre quaisquer outras práticas do projeto.
- Toda revisão de PR (humana ou automatizada) MUST verificar conformidade com os
  princípios; violações bloqueiam o merge ou exigem justificativa em
  "Complexity Tracking".
- Emendas são feitas via PR dedicado (`docs: amend constitution ...`) contendo:
  motivação, impacto e plano de migração quando aplicável.
- Versionamento semântico da constituição: MAJOR para remoção/redefinição de
  princípios; MINOR para novos princípios/seções; PATCH para esclarecimentos.
- Revisão de conformidade a cada release minor.

**Version**: 1.3.0 | **Ratified**: 2026-12-04 | **Last Amended**: 2026-12-08
