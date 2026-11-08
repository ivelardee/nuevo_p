$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (-not $env:E2E_PASSWORD -or $env:E2E_PASSWORD.Length -lt 12) { throw 'Define E2E_PASSWORD con al menos 12 caracteres para los usuarios temporales.' }
& ./mvnw.cmd -q test-compile dependency:build-classpath '-Dmdep.includeScope=test' '-Dmdep.outputFile=target/e2e-classpath.txt'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$dependencies = (Get-Content target/e2e-classpath.txt -Raw).Trim()
$javaProcess = Start-Process -FilePath (Get-Command java).Source -ArgumentList @(
    '-cp', "`"target/test-classes;target/classes;$dependencies`"", 'com.example.acceso.e2e.E2eApplication'
) -WindowStyle Hidden -PassThru -Wait -RedirectStandardOutput 'target/e2e-server.log' -RedirectStandardError 'target/e2e-server-error.log'
exit $javaProcess.ExitCode
