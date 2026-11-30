param(
    [switch]$SemTestes
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$raiz = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $raiz

$out = Join-Path $raiz "out"
$outTestes = Join-Path $raiz "out-test"
$junit = Join-Path $raiz "lib\junit-platform-console-standalone-1.10.2.jar"
$separador = [IO.Path]::PathSeparator
$pastaTestes = Join-Path $raiz "src\test\java"

Write-Host "Compilando a aplicacao..."
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Path $out | Out-Null

$fontes = Get-ChildItem -Path (Join-Path $raiz "src\main\java") -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }
& javac -encoding UTF-8 -d $out $fontes
if ($LASTEXITCODE -ne 0) {
    throw "Falha ao compilar o codigo principal."
}

Copy-Item -Path (Join-Path $raiz "src\main\resources\*") -Destination $out -Recurse -Force

if ($SemTestes) {
    Write-Host "Aplicacao compilada em: $out"
    exit 0
}

$arquivosTeste = @()
if (Test-Path $pastaTestes) {
    $arquivosTeste = @(Get-ChildItem -Path $pastaTestes -Recurse -Filter *.java)
}

if ($arquivosTeste.Count -eq 0) {
    if (Test-Path $outTestes) { Remove-Item -Recurse -Force $outTestes }
    Write-Host ""
    Write-Host "Nenhum teste automatizado encontrado em src\test\java."
    Write-Host "Aplicacao compilada em: $out"
    exit 0
}

if (-not (Test-Path $junit)) {
    Write-Host "Baixando JUnit 5..."
    New-Item -ItemType Directory -Force -Path (Join-Path $raiz "lib") | Out-Null
    Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar" -OutFile $junit
}

Write-Host "Compilando os testes..."
if (Test-Path $outTestes) { Remove-Item -Recurse -Force $outTestes }
New-Item -ItemType Directory -Path $outTestes | Out-Null

$testes = $arquivosTeste | ForEach-Object { $_.FullName }
& javac -encoding UTF-8 -cp "$out$separador$junit" -d $outTestes $testes
if ($LASTEXITCODE -ne 0) {
    throw "Falha ao compilar os testes."
}

Write-Host "Executando a suite de testes..."
Write-Host ""
& java "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -jar $junit execute --class-path "$out$separador$outTestes" --scan-class-path --details=tree --disable-banner
if ($LASTEXITCODE -ne 0) {
    throw "Um ou mais testes falharam."
}

Write-Host ""
Write-Host "Todos os testes passaram."
