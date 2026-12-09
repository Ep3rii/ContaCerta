# Releases e entrega do app

[← Documentação](../README.md)

Este documento explica como uma versão do ContaCerta nasce, como é numerada e como o APK chega a
quem vai instalar. Tudo é automático a partir da `main`; o único passo manual é configurar, uma vez,
os secrets descritos abaixo.

## Fluxo

```text
PR integrado na main (título em Conventional Commits)
        │
        ▼
[Release] release-please abre/atualiza o PR "chore: release X.Y.Z"
        │   ├── CHANGELOG.md com as novidades em português
        │   └── app/build.gradle.kts com a nova versão
        │ merge manual (squash) depois do CI verde
        ▼
tag vX.Y.Z + GitHub Release
        │
        ▼
[Release / publicar] ambiente "producao" (sem registrar deployment)
        ├── ContaCerta-vX.Y.Z.apk     (instalação direta no aparelho)
        ├── ContaCerta-vX.Y.Z.aab     (envio para a Google Play, quando houver)
        └── ContaCerta-vX.Y.Z.sha256  (conferência de integridade)
```

O workflow está em [`.github/workflows/release.yml`](../../.github/workflows/release.yml) e a
configuração do release-please em [`release-please-config.json`](../../release-please-config.json) e
[`.release-please-manifest.json`](../../.release-please-manifest.json).

## Como a versão é calculada

A versão segue o [versionamento semântico](https://semver.org/lang/pt-BR/) e é derivada dos títulos
dos PRs integrados (que viram as mensagens dos commits na `main`):

| Título do PR | Efeito enquanto a versão for 0.x | Efeito a partir da 1.0.0 |
|--------------|----------------------------------|--------------------------|
| `fix: ...` | patch (0.1.0 → 0.1.1) | patch (1.0.0 → 1.0.1) |
| `feat: ...` | minor (0.1.0 → 0.2.0) | minor (1.0.0 → 1.1.0) |
| `feat!: ...` ou rodapé `BREAKING CHANGE:` | minor (0.1.0 → 0.2.0) | major (1.0.0 → 2.0.0) |
| `docs:`, `test:`, `ci:`, `build:`, `chore:`, `refactor:` | não gera release sozinho | não gera release sozinho |

No app:

- `versionName` é a versão semântica (ex.: `0.2.0`). Fica numa única linha de
  [`app/build.gradle.kts`](../../app/build.gradle.kts) marcada com `x-release-please-version`; o
  release-please a atualiza sozinho. Não edite essa linha à mão.
- `versionCode` é calculado a partir dela: `major × 10000 + minor × 100 + patch` (0.2.0 → 200,
  1.4.12 → 10412). Assim ele sempre cresce, exigência do Android para atualizar o app instalado.
  Limite: minor e patch até 99.

Para lançar a 1.0.0 quando a v1 estiver completa, integre um PR com o rodapé
`Release-As: 1.0.0` na descrição do commit.

## Ambiente `producao`

O job que gera os arquivos assinados roda no ambiente **producao** do GitHub. Os secrets de assinatura ficam guardados nesse ambiente, não no repositório, e só esse job
os enxerga.

Desde a **1.0.0** (2026-12-09), o primeiro lançamento oficial, cada publicação fica registrada também na aba
*Deployments* do repositório, no ambiente **producao** (`deployment: true` no `release.yml`), e as versões saem como
versões normais, não mais como *Pre-release* (`"prerelease": false` no `release-please-config.json`). Entre
2026-12-08 e a 0.32.0, com o app em pré-alfa, as versões saíam só em *Releases*, marcadas como *Pre-release*.

Opcionalmente, em *Settings → Environments → producao*, você pode exigir aprovação manual
(*Required reviewers*) antes de cada publicação.

## Atualizar sem desinstalar

Instalar a versão nova por cima mantém os dados, porque toda versão tem:
- a mesma chave de assinatura: o `release.yml` confere o certificado e não publica o APK se ele mudar;
- um `versionCode` maior que o anterior, calculado a partir da versão;
- migração do banco a cada mudança de estrutura, testada em `MigracaoTest`. Apagar e recriar o banco
  (`fallbackToDestructiveMigration`) é proibido.

## Configuração única da assinatura

O Android só instala atualizações assinadas com a **mesma chave**. Gere a chave uma vez e guarde uma
cópia de segurança fora do computador: se ela for perdida, quem instalou o app terá que desinstalar
(e perder os dados locais) para instalar a versão nova.

1. Gerar a chave (fora da pasta do projeto; o `.gitignore` já ignora `*.jks`, mas não arrisque):

   ```powershell
   keytool -genkeypair -v -keystore $HOME\contacerta-release.jks -alias contacerta `
     -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Salvar os secrets no ambiente `producao` (cada comando pede o valor; nada fica em arquivo):

   ```powershell
   $b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\contacerta-release.jks"))
   $b64 | gh secret set ANDROID_KEYSTORE_BASE64 --env producao
   gh secret set ANDROID_KEYSTORE_PASSWORD --env producao
   gh secret set ANDROID_KEY_ALIAS --env producao        # contacerta
   gh secret set ANDROID_KEY_PASSWORD --env producao
   ```

3. Conferir: `gh secret list --env producao` deve listar os quatro nomes.

Sem esses secrets, a release é criada, mas o job `publicar` falha com a mensagem
"Secrets de assinatura ausentes" e nenhum APK é anexado. Depois de configurá-los, reexecute o job
pela aba *Actions*.

### Gerar um APK assinado localmente

```powershell
$env:CONTACERTA_KEYSTORE_FILE = "$HOME\contacerta-release.jks"
$env:CONTACERTA_KEYSTORE_PASSWORD = "<senha>"
$env:CONTACERTA_KEY_ALIAS = "contacerta"
$env:CONTACERTA_KEY_PASSWORD = "<senha>"
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

Sem essas variáveis, `assembleRelease` assina com a chave de debug. Esse APK serve para testes e não instala por cima da
versão publicada.

## Instalar uma versão

1. Abra a página *Releases* do repositório no aparelho e baixe `ContaCerta-vX.Y.Z.apk`.
2. Permita a instalação de apps desta origem quando o Android pedir.
3. Para conferir a integridade no computador:
   `Get-FileHash ContaCerta-vX.Y.Z.apk -Algorithm SHA256` deve bater com o arquivo `.sha256`.

Atualizações instalam por cima da versão anterior e mantêm os dados.

## Problemas comuns

| Sintoma | Causa | O que fazer |
|---------|-------|-------------|
| Nenhum PR de release aparece | Secret `AUTOMATION_TOKEN` ausente (aviso no job) ou só houve commits `docs/test/ci/chore` | Configurar o token ([automacao-github.md](automacao-github.md)) ou aguardar um `feat`/`fix` |
| Job `publicar` falha em "Preparar a chave" | Secrets de assinatura ausentes no ambiente | Seguir "Configuração única da assinatura" e reexecutar o job |
| "App não instalado" ao atualizar | APK assinado com outra chave | Usar sempre a mesma chave; conferir o alias e o arquivo |
| Versão errada no PR de release | Título de PR fora de Conventional Commits | Corrigir o título dos próximos PRs; o CI (`pr-title`) já bloqueia títulos inválidos |
