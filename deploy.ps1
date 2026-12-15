$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
 if (!$env:SKIP_WEB) {
  npm --prefix frontend run build
  if ($LASTEXITCODE) {throw 'Vue build failed'}
 }
 mvn -B -ntp -f backend/pom.xml clean package
 if ($LASTEXITCODE) {throw 'Maven build failed'}
 $env:APP_DOCKERFILE='Dockerfile.runtime'
 docker compose up -d --build
 if ($LASTEXITCODE) {throw 'Compose deployment failed'}
} finally {Pop-Location}
