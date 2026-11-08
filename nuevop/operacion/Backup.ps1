[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$DefaultsFile,
    [Parameter(Mandatory)][ValidatePattern('^[A-Za-z0-9_]+$')][string]$Database,
    [Parameter(Mandatory)][string]$DataDirectory,
    [Parameter(Mandatory)][string]$Destination,
    [string]$DumpExecutable = 'mysqldump'
)
$ErrorActionPreference = 'Stop'
$config = (Resolve-Path -LiteralPath $DefaultsFile).Path
$data = (Resolve-Path -LiteralPath $DataDirectory).Path
$destinationPath = [IO.Path]::GetFullPath($Destination)
foreach ($folder in @('imagenes', 'contenido-inicio')) {
    $source = Join-Path $data $folder
    if ($destinationPath.StartsWith($source + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase) -or $destinationPath -eq $source) {
        throw 'El respaldo no puede guardarse dentro de los archivos que se van a copiar.'
    }
}
$backup = Join-Path $destinationPath ($Database + '-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [guid]::NewGuid().ToString('N').Substring(0,8))
New-Item -ItemType Directory -Path $backup -Force | Out-Null
$dump = Join-Path $backup 'database.sql'
# Sin --databases: el volcado no selecciona ni recrea la base original al restaurar.
& $DumpExecutable "--defaults-extra-file=$config" --single-transaction --skip-lock-tables --routines --events --triggers --hex-blob --default-character-set=utf8mb4 --skip-add-drop-table "--result-file=$dump" $Database
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $dump) -or (Get-Item -LiteralPath $dump).Length -eq 0) {
    throw 'Fallo mysqldump. El respaldo incompleto no tiene manifiesto y no se puede restaurar.'
}
$filesPath = Join-Path $backup 'files'
New-Item -ItemType Directory -Path $filesPath | Out-Null
foreach ($folder in @('imagenes', 'contenido-inicio')) {
    $source = Join-Path $data $folder
    if (Test-Path -LiteralPath $source) {
        $links = @(Get-Item -LiteralPath $source; Get-ChildItem -LiteralPath $source -Recurse -Force) | Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint }
        if ($links) { throw 'No se admiten enlaces simbolicos en los datos del respaldo.' }
        Copy-Item -LiteralPath $source -Destination $filesPath -Recurse
    }
}
$entries = @(Get-ChildItem -LiteralPath $backup -File -Recurse -Force | ForEach-Object {
    [ordered]@{ path = $_.FullName.Substring($backup.Length + 1).Replace('\','/'); sha256 = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash }
})
[ordered]@{ version = 1; database = $Database; createdUtc = [DateTime]::UtcNow.ToString('o'); files = $entries } |
    ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $backup 'manifest.json') -Encoding UTF8
Write-Output $backup
