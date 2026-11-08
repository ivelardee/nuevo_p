[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$BackupDirectory,
    [Parameter(Mandatory)][string]$DefaultsFile,
    [Parameter(Mandatory)][ValidatePattern('^[A-Za-z0-9_]+$')][string]$TargetDatabase,
    [Parameter(Mandatory)][string]$TargetDataDirectory,
    [string]$MysqlExecutable = 'mysql',
    [switch]$Apply
)
$ErrorActionPreference = 'Stop'
$backup = (Resolve-Path -LiteralPath $BackupDirectory).Path.TrimEnd('\','/')
$config = (Resolve-Path -LiteralPath $DefaultsFile).Path
$target = [IO.Path]::GetFullPath($TargetDataDirectory).TrimEnd('\','/')
if ($target -eq $backup -or $target.StartsWith($backup + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) { throw 'El destino no puede estar dentro del respaldo.' }
if (Test-Path -LiteralPath $target) {
    if (-not (Test-Path -LiteralPath $target -PathType Container) -or (Get-ChildItem -LiteralPath $target -Force | Select-Object -First 1)) { throw 'El directorio de destino debe estar vacio.' }
}
for ($parent = [IO.DirectoryInfo]::new($target); $null -ne $parent; $parent = $parent.Parent) {
    if ($parent.Exists -and ($parent.Attributes -band [IO.FileAttributes]::ReparsePoint)) { throw 'El destino no puede atravesar enlaces simbolicos.' }
}
$manifest = Get-Content -LiteralPath (Join-Path $backup 'manifest.json') -Raw | ConvertFrom-Json
if ($manifest.version -ne 1) { throw 'Version de respaldo no soportada.' }
$known = @{}
foreach ($entry in $manifest.files) {
    $relative = [string]$entry.path
    if ($relative -ne 'database.sql' -and $relative -notmatch '^files/(imagenes|contenido-inicio)/') { throw 'Ruta no permitida en el manifiesto.' }
    if ($relative -match '(^|[/\\])\.\.([/\\]|$)|:|[\r\n]' -or [IO.Path]::IsPathRooted($relative)) { throw 'Ruta insegura en el manifiesto.' }
    $file = [IO.Path]::GetFullPath((Join-Path $backup $relative))
    if (-not $file.StartsWith($backup + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase) -or $known.ContainsKey($file)) { throw 'Ruta invalida o duplicada.' }
    if (-not (Test-Path -LiteralPath $file -PathType Leaf) -or (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $entry.sha256) { throw "Archivo ausente o alterado: $relative" }
    $known[$file] = $true
}
if (-not $known.ContainsKey((Join-Path $backup 'database.sql'))) { throw 'Falta el volcado en el manifiesto.' }
foreach ($item in Get-ChildItem -LiteralPath $backup -Recurse -Force) {
    if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'El respaldo contiene enlaces simbolicos.' }
    if (-not $item.PSIsContainer -and $item.Name -ne 'manifest.json' -and -not $known.ContainsKey($item.FullName)) { throw 'El respaldo contiene archivos sin verificar.' }
}
$count = & $MysqlExecutable "--defaults-extra-file=$config" --batch --skip-column-names "--database=$TargetDatabase" "--execute=SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()"
if ($LASTEXITCODE -ne 0) { throw 'No se pudo comprobar la base destino. Debe existir y estar vacia.' }
if (($count -join '').Trim() -ne '0') { throw 'La base destino contiene tablas; no se sobrescribira.' }
if (-not $Apply) { Write-Output 'Respaldo y destinos verificados. Use -Apply para restaurar.'; return }
$dump = (Join-Path $backup 'database.sql').Replace('\','/')
if ($dump -match '[\r\n;]') { throw 'Ruta de volcado no admitida por el cliente MySQL.' }
& $MysqlExecutable "--defaults-extra-file=$config" --default-character-set=utf8mb4 "--database=$TargetDatabase" "--execute=source $dump"
if ($LASTEXITCODE -ne 0) { throw 'Fallo la restauracion SQL. Revise la base de ensayo antes de reintentar.' }
New-Item -ItemType Directory -Path $target -Force | Out-Null
foreach ($folder in @('imagenes','contenido-inicio')) {
    $source = Join-Path $backup "files/$folder"
    if (Test-Path -LiteralPath $source) { Copy-Item -LiteralPath $source -Destination $target -Recurse }
}
Write-Output 'Base y archivos restaurados. Verifique la aplicacion antes de usarlos.'
