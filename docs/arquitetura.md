# Arquitetura

O ContaCerta é um app Android nativo que guarda tudo no aparelho. Não há servidor: o banco local é a fonte de verdade.

## Módulos

```mermaid
flowchart TD
    app["<b>app</b><br>telas, ViewModels e peças visuais"]
    data["<b>data</b><br>banco, arquivos, backup e sincronização"]
    domain["<b>domain</b><br>regras e cálculos em Kotlin puro"]
    benchmark["<b>benchmark</b><br>medição de desempenho"]
    app --> data
    app --> domain
    data --> domain
    benchmark -. mede .-> app
```

| Módulo | Responsabilidade | Não pode |
| --- | --- | --- |
| [`domain`](../domain/src/main/kotlin/br/app/contacerta/domain) | Cálculos, validações, regra 50/30/20, importação | Depender de Android, Room ou Compose |
| [`data`](../data/src/main/kotlin/br/app/contacerta/data) | Room com SQLCipher, planilhas, backup, sincronização e preferências | Conter regras de tela |
| [`app`](../app/src/main/kotlin/br/app/contacerta) | Compose, navegação, ViewModels, bloqueio | Fazer contas com dinheiro ou acessar o banco direto |

## O caminho de um lançamento

```mermaid
sequenceDiagram
    actor Pessoa
    participant Tela as LancamentoFormScreen
    participant VM as LancamentoFormViewModel
    participant Regra as SalvarLancamento (domain)
    participant Banco as LancamentoRepositoryImpl (data)
    Pessoa->>Tela: toca em Salvar
    Tela->>VM: salvar()
    VM->>Regra: formulário
    Regra->>Regra: valida e converte em centavos
    Regra->>Banco: grava em uma transação
    Banco-->>Tela: as telas abertas se atualizam sozinhas (Flow)
```

## Decisões que aparecem no código todo

- **Dinheiro em centavos.** `Money` guarda um `Long`. `Double` e `Float` são proibidos em valores.
- **A mesma conta em dois lugares.** Os totais são calculados em SQL, pela velocidade, e em Kotlin, pela clareza. O
  `ResumoDaoTest` garante que os dois dão o mesmo número.
- **Exclusão marcada, não apagada.** O registro ganha `deleted_at`, para a exclusão chegar aos outros aparelhos e poder ser
  desfeita em "Recuperar lançamentos excluídos".
- **Grupo interno.** A pessoa escolhe só a faixa da regra; o lançamento guarda um grupo, compatível com planilhas e
  backups antigos. Veja `GrupoInterno`.

## Sincronização

```mermaid
flowchart LR
    A["Aparelho A"] <-->|arquivo cifrado| S["Drive ou outro serviço<br>da própria pessoa"]
    S <-->|arquivo cifrado| B["Aparelho B"]
```

Ao sincronizar, o app lê o arquivo, junta os dados ao banco e grava o resultado, nessa ordem. No mesmo registro, vale a
alteração mais recente, inclusive entre excluir e restaurar. Se o arquivo fosse apagar muitos lançamentos, o app
pergunta antes. Um arquivo que não pôde ser lido nunca é sobrescrito. Detalhes
em [Sincronização por arquivo](guias/sincronizacao-por-arquivo.md).

## Peças visuais

As telas só montam peças de [`ui/components`](../app/src/main/kotlin/br/app/contacerta/ui/components), uma por arquivo. O
build falha se uma tela usar um elemento do Material diretamente.

| Família | Exemplos |
| --- | --- |
| Estrutura | `TelaComTitulo`, `BarraTitulo`, `BarraNavegacao`, `CabecalhoPeriodo`, `PainelInferior` |
| Botões | `BotaoPrincipal`, `BotaoContorno`, `BotaoTexto`, `BotaoIcone`, `MenuIcone` |
| Campos | `CampoTexto`, `CampoMoeda`, `CampoSenha`, `CampoData`, `CampoBusca`, `SeletorOpcoes` |
| Linhas de cartão | `LinhaNavegacao`, `LinhaInterruptor`, `LinhaSelecao`, `LinhaTexto`, `LinhaValor`, `LinhaTotal` |
| Cartões | `Cartao`, `CartaoSaldo`, `CartaoFaixa`, `CartaoMovimento`, `CartaoAlertas` |
| Gráficos | `RoscaRegra`, `GraficoBarrasMensal`, `BarraComMeta`, `BarraProporcao` |
| Textos | `TituloTela`, `TituloSecao`, `TextoCorpo`, `TextoApoio`, `TextoErro`, `ValorMonetario` |
| Avisos e janelas | `Janela`, `EstadoVazio`, `EstadoErro`, `EstadoDestaque`, `Andamento`, `AvisosRapidos` |

## Tecnologias

| Para | Usamos |
| --- | --- |
| Interface | Jetpack Compose, Material 3, Navigation |
| Injeção de dependências | Hilt |
| Banco | Room e SQLCipher |
| Preferências | DataStore |
| Planilhas | Leitor e escritor próprios de `.xlsx` e `.csv`; Apache POI para `.xls` |
| Trabalho em segundo plano | WorkManager |
| Testes | JUnit, Robolectric, Roborazzi (imagens das telas), Kover (cobertura) |
| Qualidade | ktlint, detekt, Android Lint |

As versões ficam em [`libs.versions.toml`](../gradle/libs.versions.toml), e os porquês, nas
[decisões de arquitetura](README.md#decisões-de-arquitetura).
