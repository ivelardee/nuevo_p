[CmdletBinding()]
param(
    [string]$DefaultsFile = (Join-Path $env:LOCALAPPDATA 'NaturalTime/config/backup.cnf'),
    [string]$Destination = (Join-Path $env:LOCALAPPDATA 'NaturalTime/respaldos-diarios'),
    [string]$DumpExecutable = 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe'
)
$ErrorActionPreference = 'Stop'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
New-Item -ItemType Directory -Path $Destination -Force | Out-Null
$statusFile = Join-Path $Destination 'ultimo-respaldo.json'
try {
    $backup = & (Join-Path $PSScriptRoot 'Backup.ps1') -DefaultsFile $DefaultsFile -Database natural_time -DataDirectory $project -Destination $Destination -DumpExecutable $DumpExecutable
    if (-not (Test-Path -LiteralPath (Join-Path $backup 'manifest.json'))) { throw 'El respaldo no produjo un manifiesto verificable.' }
    @{ estado='OK'; fechaUtc=[DateTime]::UtcNow.ToString('o'); directorio=$backup } | ConvertTo-Json | Set-Content -LiteralPath $statusFile -Encoding UTF8
    Write-Output "Respaldo terminado: $backup"
} catch {
    @{ estado='ERROR'; fechaUtc=[DateTime]::UtcNow.ToString('o'); mensaje='No se pudo completar el respaldo. Revisar disponibilidad de MySQL, permisos y espacio.' } | ConvertTo-Json | Set-Content -LiteralPath $statusFile -Encoding UTF8
    throw
}
