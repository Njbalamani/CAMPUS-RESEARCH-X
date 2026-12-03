#requires -Version 5.1
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$RepoRoot = Split-Path -Parent $PSScriptRoot
$Backend = Join-Path $RepoRoot 'backend'
$Frontend = Join-Path $RepoRoot 'frontend'

function Fail([string]$Message) {
    Write-Host "ERROR: $Message" -ForegroundColor Red
    exit 1
}

function Assert-Command([string]$Name, [string]$Hint) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        Fail "$Name was not found. $Hint"
    }
}

function Get-JavaMajorVersion {
    $output = & java -version 2>&1 | Out-String
    if ($output -match 'version "(\d+)(?:\.(\d+))?') {
        if ($Matches[1] -eq '1') {
            return [int]$Matches[2]
        }
        return [int]$Matches[1]
    }
    return $null
}

Assert-Command 'java' 'Install Java 21 and ensure java is on PATH.'

$javaMajor = Get-JavaMajorVersion
if ($null -eq $javaMajor) {
    Fail 'Unable to determine the Java version. Run java -version and verify Java 21 is installed.'
}
if ($javaMajor -lt 21) {
    Fail "Java 21 or newer is required. Detected Java $javaMajor."
}

Assert-Command 'node' 'Install Node.js 20 (Node.js 18 or newer is supported) and ensure node is on PATH.'

$nodeVersion = & node -v 2>&1
if ($nodeVersion -match '^v(\d+)') {
    $nodeMajor = [int]$Matches[1]
    if ($nodeMajor -lt 18) {
        Fail "Node.js 18 or newer is required. Detected $nodeVersion."
    }
} else {
    Fail "Unable to determine the Node.js version. Detected: $nodeVersion"
}

Assert-Command 'npm.cmd' 'Install Node.js with npm and ensure npm.cmd is on PATH.'

$mvnw = Join-Path $Backend 'mvnw.cmd'
$packageJson = Join-Path $Frontend 'package.json'
$nodeModules = Join-Path $Frontend 'node_modules'

if (-not (Test-Path -LiteralPath $mvnw)) {
    Fail "Maven wrapper not found at $mvnw."
}
if (-not (Test-Path -LiteralPath $packageJson)) {
    Fail "Frontend package.json not found at $packageJson."
}
if (-not (Test-Path -LiteralPath $nodeModules)) {
    Fail "Frontend dependencies are not installed. Run: cd `"$Frontend`"; npm.cmd ci"
}

Write-Host 'Starting CampusResearchX development services...' -ForegroundColor Cyan
Write-Host 'Backend:  http://localhost:8080/api' -ForegroundColor Green
Write-Host 'Swagger:  http://localhost:8080/swagger-ui.html' -ForegroundColor Green
Write-Host 'Frontend: http://localhost:5173' -ForegroundColor Green
Write-Host 'H2:       http://localhost:8080/h2-console' -ForegroundColor Green

Start-Process -FilePath 'powershell.exe' -WorkingDirectory $Backend -ArgumentList @('-NoExit', '-Command', '.\mvnw.cmd spring-boot:run')
Start-Process -FilePath 'powershell.exe' -WorkingDirectory $Frontend -ArgumentList @('-NoExit', '-Command', 'npm.cmd run dev')

Write-Host 'Started backend and frontend in separate PowerShell windows.' -ForegroundColor Cyan
