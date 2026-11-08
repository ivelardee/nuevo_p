$ErrorActionPreference = 'Stop'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
$taskPath = Join-Path ([IO.Path]::GetTempPath()) ('natural-time-test-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $taskPath | Out-Null
$dataPath = Join-Path $taskPath 'datos originales'
New-Item -ItemType Directory -Path (Join-Path $dataPath 'imagenes') -Force | Out-Null
Set-Content -LiteralPath (Join-Path $dataPath 'imagenes/test.txt') -Value 'imagen de prueba' -Encoding UTF8
$config = Join-Path $taskPath 'cliente.cnf'
Set-Content -LiteralPath $config -Value '[client]' -Encoding ASCII
function global:FakeDump {
    $file = ($args | Where-Object { $_ -like '--result-file=*' }).Substring(14)
    [IO.File]::WriteAllText($file, 'CREATE TABLE prueba(id INT);')
    $global:LASTEXITCODE = 0
}
function global:FakeMysql {
    $global:LASTEXITCODE = 0
    if (($args -join ' ') -match 'SELECT COUNT') { '0' }
}
& (Join-Path $project 'operacion/Backup.ps1') -DefaultsFile $config -Database prueba -DataDirectory $dataPath -Destination (Join-Path $taskPath 'respaldos') -DumpExecutable FakeDump | Out-Null
$backup = (Get-ChildItem -LiteralPath (Join-Path $taskPath 'respaldos') -Directory | Select-Object -First 1).FullName
$target = Join-Path $taskPath 'restaurado'
& (Join-Path $project 'operacion/Restore.ps1') -BackupDirectory $backup -DefaultsFile $config -TargetDatabase prueba -TargetDataDirectory $target -MysqlExecutable FakeMysql | Out-Null
if (Test-Path -LiteralPath $target) { throw 'La comprobacion sin Apply modifico el destino' }
& (Join-Path $project 'operacion/Restore.ps1') -BackupDirectory $backup -DefaultsFile $config -TargetDatabase prueba -TargetDataDirectory $target -MysqlExecutable FakeMysql -Apply | Out-Null
if (-not (Test-Path -LiteralPath (Join-Path $target 'imagenes/test.txt'))) { throw 'No se restauraron los archivos' }
$rejected = $false
try {
    & (Join-Path $project 'operacion/Restore.ps1') -BackupDirectory $backup -DefaultsFile $config -TargetDatabase prueba -TargetDataDirectory $target -MysqlExecutable FakeMysql -Apply | Out-Null
} catch { $rejected = $true }
if (-not $rejected) { throw 'No se rechazo un destino con archivos existentes' }
function global:FakeMysqlOccupied { $global:LASTEXITCODE = 0; '1' }
$rejected = $false
try {
    & (Join-Path $project 'operacion/Restore.ps1') -BackupDirectory $backup -DefaultsFile $config -TargetDatabase prueba -TargetDataDirectory (Join-Path $taskPath 'base-ocupada') -MysqlExecutable FakeMysqlOccupied -Apply | Out-Null
} catch { $rejected = $true }
if (-not $rejected -or (Test-Path -LiteralPath (Join-Path $taskPath 'base-ocupada'))) { throw 'No se protegio una base con tablas existentes' }
Set-Content -LiteralPath (Join-Path $backup 'database.sql') -Value 'alterado'
$rejected = $false
try {
    & (Join-Path $project 'operacion/Restore.ps1') -BackupDirectory $backup -DefaultsFile $config -TargetDatabase prueba -TargetDataDirectory (Join-Path $taskPath 'otro') -MysqlExecutable FakeMysql | Out-Null
} catch { $rejected = $true }
if (-not $rejected) { throw 'No se detecto un respaldo corrupto' }
Write-Output 'OK: respaldo, verificacion, restauracion, rechazo de datos alterados y proteccion de destinos ocupados. MySQL simulado.'
Write-Output "Archivos de prueba temporales: $taskPath"
