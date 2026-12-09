# ContaCerta

App Android de finanças pessoais (Kotlin, Compose), em português do Brasil. Módulos: `domain` (regras puras), `data`
(banco, arquivos, sincronização) e `app` (telas).

- A [constituição](.specify/memory/constitution.md) prevalece. O Princípio VIII (Código Limpo) vale para todo código
  novo ou editado: até 300 linhas e um tipo por arquivo, nomes buscáveis, tipos explícitos, testes antes do código,
  até 2 níveis de aninhamento, erros e logs com contexto e sem dados da pessoa.
- `config/codigo-limpo/pendentes.txt` lista os arquivos antigos fora da regra. Só pode diminuir: ao mexer num deles,
  deixe-o conforme e tire-o da lista.
- Elementos visuais ficam em `ui/components`, um por arquivo; as telas só montam peças (spec 005). As telas antigas fora
  da regra estão em `config/codigo-limpo/telas-pendentes.txt`, que também só pode diminuir.
- Siga o [roadmap](docs/roadmap.md) em ordem. A cada implementação, atualize-o junto com o README e o
  [pendencias.md](pendencias.md) (estado atual, o que falta, decisões certas e erradas). Teste só a área
  alterada; a verificação abaixo roda uma vez por entrega (5 implementações).
- Antes de enviar: `./gradlew ktlintCheck detekt lint testDebugUnitTest :domain:test verifyRoborazziDebug koverVerify assembleRelease`.
