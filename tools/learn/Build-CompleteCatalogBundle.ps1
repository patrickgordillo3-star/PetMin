$ErrorActionPreference = 'Stop'
$androidRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$learnRoot = Join-Path (Split-Path $androidRoot -Parent) 'PetMin-Learn'
$jar = Join-Path $learnRoot 'target/petmin-learn-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Compila y prueba el servidor antes de generar la entrega.' }
$release = Join-Path $androidRoot ('build/learn-server/complete-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $release -Force | Out-Null
Copy-Item -LiteralPath $jar -Destination (Join-Path $release 'petmin-learn.jar')
foreach ($name in @('update-complete-catalog.sh','deployment-checks.sh','verify-complete-catalog.py')) {
    Copy-Item -LiteralPath (Join-Path $androidRoot "deploy/learn/$name") -Destination (Join-Path $release $name)
}
$hashes = Get-ChildItem -LiteralPath $release -File | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
}
[IO.File]::WriteAllText((Join-Path $release 'SHA256SUMS'),(($hashes -join "`n") + "`n"),[Text.UTF8Encoding]::new($false))
$archive = Join-Path $androidRoot 'build/learn-server/petmin-learn-complete.tar.gz'
& tar.exe -czf $archive -C $release .
if ($LASTEXITCODE -ne 0) { throw 'No se pudo generar la actualización completa.' }
Write-Output "Entrega lista: $archive"
Write-Output 'Solo JAR, scripts y verificaciones. No incluye bases ni credenciales.'
