---
name: "speckit-verify"
description: "Roda os quality gates da constituição do ContaCerta (ktlint, detekt, Android Lint, testes unitários, cobertura Kover) após o /speckit-implement. Chamado automaticamente pelo hook after_implement."
compatibility: "Requer projeto Gradle com gradlew na raiz"
metadata:
  author: "contacerta"
  version: "1.0.0"
user-invocable: true
disable-model-invocation: false
---

## Objetivo

Confirmar que o que foi implementado passa nos quality gates locais antes do commit. Não corrige nada
sozinho: só executa, resume e diz o que falhou.

## Passos

1. Se não existe `gradlew`/`gradlew.bat` na raiz → resultado **SEM CÓDIGO** ("nada a verificar ainda")
   e encerrar com sucesso.
2. Rodar a partir da raiz (no Windows usar `.\gradlew.bat`), com timeout longo e `--continue` para
   coletar todas as falhas de uma vez:
   `gradlew ktlintCheck detekt lint testDebugUnitTest verifyRoborazziDebug koverVerify --continue`
   - `verifyRoborazziDebug` compara os screenshots com as referências em `app/src/test/screenshots/`.
   - Tarefas que ainda não existem no build → rodar sem elas e registrar como "não configurado".
3. Testes instrumentados: se `adb devices` listar algum aparelho/emulador como `device`, rodar também
   `gradlew connectedDebugAndroidTest`; sem aparelho, registrar "instrumentados: não executados (sem
   aparelho)". Não rodar testes de integração com Supabase nem benchmarks (exigem Docker/aparelho
   dedicado); apenas lembrar que existem quando a fase implementada tiver tarefas desse tipo.
4. Em caso de falha, ler os relatórios em `*/build/reports/` e resumir cada falha em uma linha
   (gate, arquivo:linha, motivo). Não mostrar valores financeiros nem segredos.

## Resultado

- **APROVADO**: todos os gates executados passaram.
- **REPROVADO**: listar as falhas. Escrever exatamente a linha `VERIFY: REPROVADO` para que o hook
  seguinte (`/speckit-git-commit`) não faça commit.
- **SEM CÓDIGO**: escrever `VERIFY: SEM CÓDIGO`.
- Aprovado: escrever `VERIFY: APROVADO`.
