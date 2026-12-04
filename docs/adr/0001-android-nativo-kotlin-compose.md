# ADR 0001 — Android nativo com Kotlin e Jetpack Compose

- **Status**: Aceito
- **Data**: 2026-12-04

## Contexto

O protótipo "Finanças Pessoal" é uma página HTML única (JavaScript + localStorage). O produto será um
app **somente Android**, offline-first, com sincronização opcional na nuvem e uso diário.

## Decisão

Desenvolver em **Kotlin + Jetpack Compose (Material 3)**, arquitetura em camadas
`domain` → `data` → `ui` com ViewModel + `StateFlow`, Hilt para injeção de dependência,
Room para persistência local e WorkManager para sincronização em segundo plano.

## Alternativas consideradas

| Alternativa | Por que não |
|-------------|-------------|
| Flutter | Ganho multiplataforma não é necessário (somente Android); camada extra entre o app e APIs do sistema (biometria, seletor de arquivos, WorkManager). |
| React Native / Expo | Reaproveitaria a lógica JS do protótipo, mas com desempenho de listas grandes e acesso nativo inferiores; ecossistema de banco local criptografado menos maduro. |
| Empacotar o HTML em WebView | Rápido, porém sem offline robusto, sem sincronização e com UX não nativa. |

## Consequências

- Melhor desempenho, acessibilidade (TalkBack) e integração com o sistema.
- Regras de cálculo do protótipo serão **reescritas em Kotlin** na camada de domínio, com testes que
  comparam os resultados com os do protótipo (SC-002 da spec 001).
- Se um dia houver iOS, a camada de domínio em Kotlin puro pode migrar para Kotlin Multiplatform.
