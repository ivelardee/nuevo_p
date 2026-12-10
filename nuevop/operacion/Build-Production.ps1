[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$temporaryRoot = [IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\','/') + [IO.Path]::DirectorySeparatorChar
$stage = Join-Path $temporaryRoot ('natural-time-build-' + [guid]::NewGuid().ToString('N'))
$output = Join-Path $project 'dist-production'
& python (Join-Path $PSScriptRoot 'package-release.py') $project $output --check
if ($LASTEXITCODE -ne 0) { throw 'Faltan archivos de entrega. No se modifico el paquete anterior.' }
New-Item -ItemType Directory -Path $stage | Out-Null
try {
    foreach ($name in @('pom.xml','mvnw','mvnw.cmd','.mvn')) {
        Copy-Item -LiteralPath (Join-Path $project $name) -Destination $stage -Recurse
    }
    New-Item -ItemType Directory -Path (Join-Path $stage 'src') | Out-Null
    Copy-Item -LiteralPath (Join-Path $project 'src/main') -Destination (Join-Path $stage 'src') -Recurse
    # Retirar la configuración privada antes de compilar.
    foreach ($name in @('application.properties','application-secrets.properties')) {
        $localConfig = Join-Path $stage ('src/main/resources/' + $name)
        if (Test-Path -LiteralPath $localConfig) { Remove-Item -LiteralPath $localConfig }
    }
    New-Item -ItemType Directory -Path (Join-Path $stage 'contenido-inicio') | Out-Null
    $content = Join-Path $project 'contenido-inicio/contenido-inicio-campos.json'
    if (Test-Path -LiteralPath $content) { Copy-Item -LiteralPath $content -Destination (Join-Path $stage 'contenido-inicio') }
    Push-Location $stage
    try {
        & ./mvnw.cmd -q -Pproduction -DskipTests clean package
        if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación de producción.' }
    } finally { Pop-Location }
    $jar = Join-Path $stage 'target/acceso-0.0.1-SNAPSHOT.jar'
    $sha = & python (Join-Path $PSScriptRoot 'verify-production.py') $jar
    if ($LASTEXITCODE -ne 0) { throw 'La inspección del JAR rechazó el paquete.' }
    New-Item -ItemType Directory -Path $output -Force | Out-Null
    Copy-Item -LiteralPath $jar -Destination $output
    ($sha.Trim() + '  acceso-0.0.1-SNAPSHOT.jar') | Set-Content -LiteralPath (Join-Path $output 'SHA256SUMS') -Encoding ASCII
    & python (Join-Path $PSScriptRoot 'package-release.py') $project $output
    if ($LASTEXITCODE -ne 0) { throw 'Falló la creación del archivo de despliegue.' }
    Write-Output "Paquete inspeccionado: $output"
} finally {
    $resolvedStage = [IO.Path]::GetFullPath($stage)
    if ($resolvedStage.StartsWith($temporaryRoot,[StringComparison]::OrdinalIgnoreCase) -and [IO.Path]::GetFileName($resolvedStage).StartsWith('natural-time-build-')) {
        Remove-Item -LiteralPath $resolvedStage -Recurse -Force
    } else { throw 'Se rechazó limpiar una ruta temporal inesperada.' }
}
