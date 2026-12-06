<#
.SYNOPSIS
  Cria o repositório ContaCerta no GitHub e aplica as regras de automação
  (somente squash, sem auto-merge, proteção da main, rótulos).

.DESCRIPTION
  Executar UMA vez, na raiz do projeto, quando as especificações estiverem aprovadas.
  Pré-requisitos: git e GitHub CLI (gh) autenticado (`gh auth status`).
  Detalhes de cada regra: docs/processo/automacao-github.md

  Observação: proteção de branch em repositório PRIVADO de conta pessoal exige
  GitHub Pro (ou repositório público). Sem isso, o passo de proteção falha e o
  script informa — o restante continua funcionando.

.EXAMPLE
  ./scripts/setup-github.ps1
  ./scripts/setup-github.ps1 -Visibility public
#>
param(
  [string]$RepoName = "ContaCerta",
  [ValidateSet("private", "public")]
  [string]$Visibility = "public",
  [string]$Description = "App Android de finanças pessoais: lançamentos, visão geral do período, regra 50/30/20, offline e criptografado.",
  [string[]]$Topics = @("android", "kotlin", "jetpack-compose", "material3", "financas-pessoais", "personal-finance", "offline-first", "room", "sqlcipher", "hilt", "spec-driven-development")
)

$ErrorActionPreference = "Stop"

function Write-Step([string]$msg) { Write-Host "`n==> $msg" -ForegroundColor Cyan }

function Invoke-GhJson([string]$method, [string]$path, [hashtable]$body) {
  $tmp = New-TemporaryFile
  try {
    ($body | ConvertTo-Json -Depth 10) | Out-File -FilePath $tmp -Encoding ascii
    gh api -X $method $path --input $tmp.FullName | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "gh api $method $path falhou (exit $LASTEXITCODE)" }
  } finally { Remove-Item $tmp -Force }
}

# 1. Repositório local -----------------------------------------------------------
# Não faz commit automático: o trabalho em andamento não deve ir junto sem revisão.
Write-Step "Conferindo o repositório git local"
if (-not (Test-Path ".git")) { throw "Rode na raiz de um repositório git com a main já commitada." }

# 2. Repositório remoto ----------------------------------------------------------
Write-Step "Criando repositório $Visibility '$RepoName' no GitHub e enviando a main"
gh repo create $RepoName "--$Visibility" --description $Description --source . --remote origin
if ($LASTEXITCODE -ne 0) { throw "Falha ao criar o repositório." }
git push -u origin main
$repo = gh repo view --json nameWithOwner --jq .nameWithOwner

# 3. Configurações de merge ------------------------------------------------------
Write-Step "Configurando merge: somente squash, sem auto-merge, apagar branch após merge"
Invoke-GhJson PATCH "repos/$repo" @{
  allow_auto_merge            = $false  # merge manual com CI verde (constituição 1.1.0)
  allow_squash_merge          = $true
  allow_merge_commit          = $false
  allow_rebase_merge          = $false
  allow_update_branch         = $true
  delete_branch_on_merge      = $true
  squash_merge_commit_title   = "PR_TITLE"
  squash_merge_commit_message = "PR_BODY"
  has_wiki                    = $false
  has_projects                = $false
  homepage                    = "https://github.com/$repo/releases"
}

# 3b. Sobre (About): tópicos, relato privado de vulnerabilidades, ambiente de deployment
Write-Step "Configurando tópicos, relato privado de vulnerabilidades e ambiente 'producao'"
gh repo edit $repo --add-topic ($Topics -join ",") | Out-Null
gh api -X PUT "repos/$repo/private-vulnerability-reporting" | Out-Null
Invoke-GhJson PUT "repos/$repo/environments/producao" @{
  deployment_branch_policy = @{ protected_branches = $false; custom_branch_policies = $true }
}
Invoke-GhJson POST "repos/$repo/environments/producao/deployment-branch-policies" @{ name = "main"; type = "branch" }

# 4. Permissões do GitHub Actions ------------------------------------------------
Write-Step "Permissões do Actions: token somente leitura por padrão, permitir criação de PRs"
Invoke-GhJson PUT "repos/$repo/actions/permissions/workflow" @{
  default_workflow_permissions     = "read"
  can_approve_pull_request_reviews = $true
}

# 5. Rótulos ---------------------------------------------------------------------
Write-Step "Criando rótulos"
$labels = @(
  @("sem-doc",        "e4e669", "PR sem mudança de documentação (justificar na descrição)"),
  @("spec",           "5319e7", "Especificações spec-kit"),
  @("documentacao",   "0075ca", "Documentação"),
  @("android",        "3ddc84", "Código do app Android"),
  @("testes",         "bfd4f2", "Testes"),
  @("ci",             "6e7781", "CI/CD e automação"),
  @("bug",            "d73a4a", "Algo não funciona"),
  @("funcionalidade", "a2eeef", "Nova funcionalidade")
)
foreach ($l in $labels) { gh label create $l[0] --color $l[1] --description $l[2] --force | Out-Null }

# 6. Proteção da main ------------------------------------------------------------
Write-Step "Protegendo a branch main (check obrigatório 'ci-ok', sem push direto)"
try {
  Invoke-GhJson PUT "repos/$repo/branches/main/protection" @{
    required_status_checks           = @{ strict = $false; contexts = @("ci-ok") }
    enforce_admins                   = $false
    required_pull_request_reviews    = $null
    restrictions                     = $null
    required_linear_history          = $true
    required_conversation_resolution = $true
    allow_force_pushes               = $false
    allow_deletions                  = $false
  }
} catch {
  Write-Warning "Não foi possível proteger a main. Em repositório privado de conta pessoal isso exige GitHub Pro. Torne o repositório público ou faça upgrade e rode novamente."
}

# 7. Próximos passos manuais -----------------------------------------------------
Write-Step "Concluído: https://github.com/$repo"
Write-Host @"

Passo manual obrigatório (você mesmo, fora deste script):
  Crie um fine-grained personal access token restrito ao repositório $repo com
  permissões Contents e Pull requests (Read and write) e salve-o como secret:

      gh secret set AUTOMATION_TOKEN --repo $repo

  (o comando pede para colar o token; ele não fica salvo em nenhum arquivo).
  Sem esse secret, o workflow 'Auto PR' e o 'Release' não funcionam.

  Para publicar o APK assinado em cada release, configure também os secrets de
  assinatura no ambiente 'producao' (docs/processo/releases-e-deploy.md).

Depois, para iniciar o desenvolvimento:
      git switch -c 001-controle-financas-pessoais
      git push -u origin 001-controle-financas-pessoais   # abre o PR (merge manual com CI verde)
"@
