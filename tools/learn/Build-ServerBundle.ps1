param(
    [string]$DatabasePath = '',
    [switch]$WithoutDatabase
)
$ErrorActionPreference = 'Stop'
$androidRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$learnRoot = Join-Path (Split-Path $androidRoot -Parent) 'PetMin-Learn'
$jar = Join-Path $learnRoot 'target/petmin-learn-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Compila y prueba PetMin Learn antes de preparar el paquete.' }
$firebase = Get-Content -LiteralPath (Join-Path $androidRoot 'app/google-services.json') -Raw | ConvertFrom-Json
if ($firebase.project_info.project_id -ne 'petmin-eb99b') { throw 'El proyecto Firebase no corresponde a PetMin.' }
$client = $firebase.client | Where-Object { $_.client_info.android_client_info.package_name -eq 'com.tecsup.petmin' } | Select-Object -First 1
if (-not $client) { throw 'No se encontró la aplicación PetMin en la configuración Firebase.' }
$key = $client.api_key[0].current_key
if ([string]::IsNullOrWhiteSpace($key)) { throw 'Falta la configuración pública de Firebase.' }
$buildRoot = Join-Path $androidRoot 'build/learn-server'
$release = Join-Path $buildRoot ('release-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $release -Force | Out-Null
if (-not $WithoutDatabase) {
    if (-not $DatabasePath) { $DatabasePath = Join-Path $learnRoot 'petminlearn-demo.mv.db' }
    if (-not (Test-Path -LiteralPath $DatabasePath)) { throw 'Falta la base local. Indica -DatabasePath o elige explícitamente -WithoutDatabase para un banco nuevo.' }
    $inputStream = $null
    $outputStream = $null
    try {
        # Exclusive access prevents copying a live H2 file. Do not stop arbitrary Java processes.
        $inputStream = [IO.File]::Open($DatabasePath, [IO.FileMode]::Open, [IO.FileAccess]::Read, [IO.FileShare]::None)
        $outputStream = [IO.File]::Create((Join-Path $release 'initial-database.mv.db'))
        $inputStream.CopyTo($outputStream)
    } catch {
        throw 'No se pudo copiar la base con acceso exclusivo. Cierra el servidor Learn local con Ctrl+C y vuelve a preparar el paquete; no copies una base en uso.'
    } finally {
        if ($null -ne $outputStream) { $outputStream.Dispose() }
        if ($null -ne $inputStream) { $inputStream.Dispose() }
    }
}
Copy-Item -LiteralPath $jar -Destination (Join-Path $release 'petmin-learn.jar')
Get-ChildItem -LiteralPath (Join-Path $androidRoot 'deploy/learn') -File | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $release $_.Name)
}
[IO.File]::WriteAllText((Join-Path $release 'firebase-web-api-key.txt'), $key, [Text.UTF8Encoding]::new($false))
$hashes = Get-ChildItem -LiteralPath $release -File | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
}
[IO.File]::WriteAllText((Join-Path $release 'SHA256SUMS'), (($hashes -join "`n") + "`n"), [Text.UTF8Encoding]::new($false))
$archive = Join-Path $buildRoot 'petmin-learn-server.tar.gz'
& tar.exe -czf $archive -C $release .
if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear el paquete del servidor.' }
Write-Output "Paquete listo: $archive"
Write-Output "Incluye base local: $(-not $WithoutDatabase). No incluye contraseñas administrativas ni credenciales privadas de Firebase."
Write-Output 'Contiene los datos del banco elegido: transferir solo al servidor autorizado por SSH; nunca subirlo a Git.'
