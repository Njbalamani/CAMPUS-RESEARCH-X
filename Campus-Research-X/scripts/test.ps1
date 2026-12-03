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

Write-Host 'Running backend tests...' -ForegroundColor Cyan
Push-Location $Backend
& .\mvnw.cmd test
$backendExit = $LASTEXITCODE
Pop-Location
if ($backendExit -ne 0) {
    Fail "Backend tests failed with exit code $backendExit."
}

Write-Host 'Running frontend type check...' -ForegroundColor Cyan
Push-Location $Frontend
& npm.cmd run typecheck
$typecheckExit = $LASTEXITCODE
if ($typecheckExit -eq 0) {
    Write-Host 'Running frontend production build...' -ForegroundColor Cyan
    & npm.cmd run build
    $buildExit = $LASTEXITCODE
} else {
    $buildExit = -1
}
Pop-Location
if ($typecheckExit -ne 0) {
    Fail "Frontend type check failed with exit code $typecheckExit."
}
if ($buildExit -ne 0) {
    Fail "Frontend build failed with exit code $buildExit."
}

Write-Host 'All checks passed.' -ForegroundColor Green
