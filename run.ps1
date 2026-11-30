param(
    [int]$Porta = 8080
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$raiz = Split-Path -Parent $MyInvocation.MyCommand.Path

& (Join-Path $raiz "build.ps1") -SemTestes
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Set-Location $raiz
Write-Host ""
Write-Host "Iniciando o Gerenciador de Tarefas na porta $Porta..."
& java -cp (Join-Path $raiz "out") br.edu.tarefas.App $Porta
