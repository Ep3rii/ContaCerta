# ContaCerta

App Android de finanças pessoais (Kotlin, Compose), em português do Brasil. Módulos: `domain` (regras puras), `data`
(banco, arquivos, sincronização) e `app` (telas).

- A [constituição](.specify/memory/constitution.md) prevalece. O Princípio VIII (Código Limpo) vale para todo código
  novo ou editado: até 300 linhas e um tipo por arquivo, nomes buscáveis, tipos explícitos, testes antes do código,
  até 2 níveis de aninhamento, erros e logs com contexto e sem dados da pessoa.
- `config/codigo-limpo/pendentes.txt` lista os arquivos antigos fora da regra. Só pode diminuir: ao mexer num deles,
  deixe-o conforme e tire-o da lista.
- Antes de enviar: `./gradlew ktlintCheck detekt lint testDebugUnitTest :domain:test verifyRoborazziDebug koverVerify assembleRelease`.
