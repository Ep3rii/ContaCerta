# Desenvolvimento

## Preparar o ambiente

Você precisa de **JDK 21** e do **Android SDK** (o Android Studio instala os dois).

```bash
git clone https://github.com/Ep3rii/ContaCerta.git
cd ContaCerta
cp local.properties.example local.properties
```

Em `local.properties`, ajuste `sdk.dir` para a pasta do Android SDK. Não é preciso nenhuma chave ou conta.

## Comandos

No Windows, use `gradlew.bat`.

| Para | Comando |
| --- | --- |
| Gerar o APK de teste | `./gradlew assembleDebug` |
| Instalar no aparelho conectado | `./gradlew installDebug` |
| Testar as regras | `./gradlew :domain:test` |
| Testar dados e telas, sem aparelho | `./gradlew testDebugUnitTest` |
| Testar uma área só | `./gradlew :app:testDebugUnitTest --tests '*ui.contas*'` |
| Testar em emulador ou aparelho | `./gradlew connectedDebugAndroidTest` |
| Formatar o código | `./gradlew ktlintFormat` |
| Comparar as imagens das telas | `./gradlew verifyRoborazziDebug` |
| Atualizar as imagens das telas | `./gradlew recordRoborazziDebug` |
| Medir o desempenho (celular no USB) | `node scripts/medir-desempenho.mjs` (no emulador, com `--emulador`, só para conferir o roteiro) |

Antes de enviar:

```bash
./gradlew ktlintCheck detekt lint testDebugUnitTest :domain:test verifyRoborazziDebug koverVerify assembleRelease
```

## Regras que o build confere

| Regra | Onde |
| --- | --- |
| Até 300 linhas e um tipo de primeiro nível por arquivo | [`codigo-limpo.gradle.kts`](../gradle/codigo-limpo.gradle.kts) |
| Telas só montam peças de `ui/components` | [`pecas-visuais.gradle.kts`](../gradle/pecas-visuais.gradle.kts) |
| Formatação e análise estática | ktlint, [detekt](../config/detekt/detekt.yml) e Android Lint |
| Cobertura mínima: 90% no domínio e 70% no total | Kover |

## Mudou a estrutura do banco?

1. Aumente a versão em `ContaCertaDatabase` e escreva a migração.
2. Acrescente o caso ao `MigracaoTest`.
3. Nunca use `fallbackToDestructiveMigration`: quem atualiza não pode perder dados.

## Problemas comuns

| Sintoma | O que fazer |
| --- | --- |
| Erro do KSP sobre "snapshots" ou cache | Rode `./gradlew --stop` e apague `app/build/kspCaches` e `data/build/kspCaches` |
| `verifyRoborazziDebug` falhou depois de mudar uma tela | Confira as imagens em `app/build/outputs/roborazzi`; se a mudança é esperada, rode `recordRoborazziDebug` |
| "App não instalado" no seu celular | O build local tem outra assinatura. Use um emulador, para não precisar desinstalar a versão publicada |

Próximos passos: [arquitetura](arquitetura.md) e [como contribuir](../CONTRIBUTING.md).
