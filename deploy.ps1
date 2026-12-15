param([switch]$SkipWeb)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
  if (-not $SkipWeb) {
    npm --prefix frontend run build
    if ($LASTEXITCODE -ne 0) { throw 'Vue build failed' }
  }
  mvn -B -ntp -f backend/pom.xml clean package
  if ($LASTEXITCODE -ne 0) { throw 'Maven package failed' }
  if ($env:APP_DOCKERFILE) { Remove-Item Env:APP_DOCKERFILE }
  docker compose up -d --build
  if ($LASTEXITCODE -ne 0) { throw 'Compose deployment failed' }
} finally {
  Pop-Location
}
