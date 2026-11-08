[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[A-Za-z0-9_]+$')][string]$Database,
    [switch]$AdoptExisting
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
& ./mvnw.cmd -q -DskipTests compile dependency:build-classpath '-Dmdep.includeScope=runtime' '-Dmdep.outputFile=target/migration-classpath.txt'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$dependencies = (Get-Content target/migration-classpath.txt -Raw).Trim()
$adopt = $AdoptExisting.IsPresent.ToString().ToLowerInvariant()
& java -cp "target/classes;$dependencies" com.example.acceso.tools.MigrationCli "--spring.datasource.url=jdbc:mysql://127.0.0.1:3306/$Database" --spring.flyway.enabled=true --spring.flyway.baseline-on-migrate=false --spring.flyway.clean-disabled=true --spring.jpa.hibernate.ddl-auto=validate --app.mercadopago.enabled=false "--app.schema.adoptar-base-existente=$adopt"
exit $LASTEXITCODE
