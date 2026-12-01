param(
    [int]$Port = 8090,
    [switch]$KeepDatabase
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function ValorDoEnv([string]$nome, [string]$padrao) {
    $arquivo = Join-Path $root ".env"
    if (Test-Path $arquivo) {
        $linha = Get-Content $arquivo | Where-Object { $_ -match "^\s*$nome\s*=" } | Select-Object -First 1
        if ($linha) {
            return ($linha -replace "^\s*$nome\s*=\s*", "").Trim()
        }
    }
    return $padrao
}

$env:DB_PORT = ValorDoEnv "DB_PORT" "5433"
$env:DB_PASSWORD = ValorDoEnv "DB_PASSWORD" ""
if ([string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    throw "DB_PASSWORD não definido no .env nem no ambiente."
}

if (-not (Test-Path (Join-Path $root "e2e/node_modules"))) {
    Write-Host "==> Instalando dependências do E2E"
    $env:npm_config_cache = Join-Path $root ".npm-cache"
    npm --prefix e2e install --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) { throw "npm install do E2E falhou." }
}

Write-Host "==> Recriando o banco de dev (volume descartado)"
docker compose down -v
if ($LASTEXITCODE -ne 0) { throw "docker compose down falhou." }
docker compose up -d --wait db
if ($LASTEXITCODE -ne 0) { throw "docker compose up falhou." }

$log = Join-Path $root ".e2e-app.log"
$errLog = Join-Path $root ".e2e-app.err.log"
Remove-Item $log, $errLog -Force -ErrorAction SilentlyContinue

$pidAntigo = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty OwningProcess
if ($pidAntigo) {
    Write-Host "==> Encerrando app antigo na porta $Port"
    Stop-Process -Id $pidAntigo -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
}

Write-Host "==> Subindo o app na porta $Port"
$app = Start-Process -FilePath (Join-Path $root "mvnw.cmd") `
    -ArgumentList @("-o", "-pl", "apresentacao-vaadin", "-am", "spring-boot:run",
        "-Dspring-boot.run.arguments=--server.port=$Port") `
    -RedirectStandardOutput $log -RedirectStandardError $errLog -PassThru

$pronto = $false
try {
    for ($i = 0; $i -lt 60; $i++) {
        Start-Sleep -Seconds 2
        try {
            $resposta = Invoke-WebRequest "http://localhost:$Port/actuator/health" -UseBasicParsing -TimeoutSec 5
            if ($resposta.StatusCode -eq 200) {
                $pronto = $true
                break
            }
        } catch {
        }
    }

    if (-not $pronto) {
        Get-Content $log -ErrorAction SilentlyContinue | Select-Object -Last 80
        Get-Content $errLog -ErrorAction SilentlyContinue | Select-Object -Last 40
        throw "O app não respondeu em http://localhost:$Port/actuator/health."
    }

    Write-Host "==> Rodando a suíte E2E"
    $env:E2E_BASE_URL = "http://localhost:$Port"
    npm --prefix e2e test
    if ($LASTEXITCODE -ne 0) {
        throw "A suíte E2E falhou (exit $LASTEXITCODE)."
    }
} finally {
    Write-Host "==> Encerrando o app"
    if ($app -and -not $app.HasExited) {
        taskkill /PID $app.Id /T /F | Out-Null
    }
    $pidDaPorta = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty OwningProcess
    if ($pidDaPorta) {
        Stop-Process -Id $pidDaPorta -Force -ErrorAction SilentlyContinue
    }

    if (-not $KeepDatabase) {
        Write-Host "==> Removendo o banco de dev"
        docker compose down -v | Out-Null
    } else {
        Write-Host "==> Banco mantido (--KeepDatabase)"
    }
}
exit 0
