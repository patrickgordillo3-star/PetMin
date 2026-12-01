$ErrorActionPreference = 'Stop'
$androidRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$learnRoot = Join-Path (Split-Path $androidRoot -Parent) 'PetMin-Learn'
$jar = Join-Path $learnRoot 'target/petmin-learn-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Compila y prueba PetMin Learn primero.' }
$buildRoot = Join-Path $androidRoot 'build/learn-server'
$release = Join-Path $buildRoot ('update-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $release -Force | Out-Null
Copy-Item -LiteralPath $jar -Destination (Join-Path $release 'petmin-learn.jar')
foreach ($file in @('update-server.sh','deployment-checks.sh')) {
    Copy-Item -LiteralPath (Join-Path $androidRoot "deploy/learn/$file") -Destination (Join-Path $release $file)
}
$hashes = Get-ChildItem -LiteralPath $release -File | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
}
[IO.File]::WriteAllText((Join-Path $release 'SHA256SUMS'), (($hashes -join "`n") + "`n"), [Text.UTF8Encoding]::new($false))
$archive = Join-Path $buildRoot 'petmin-learn-update.tar.gz'
& tar.exe -czf $archive -C $release .
if ($LASTEXITCODE -ne 0) { throw 'No se pudo generar el paquete de actualización.' }
Write-Output "Actualización lista: $archive"
Write-Output 'Incluye solo el JAR y el actualizador; no incluye base ni credenciales.'
