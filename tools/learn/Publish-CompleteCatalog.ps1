$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$archive = Join-Path $projectRoot 'build/learn-server/petmin-learn-complete.tar.gz'
if (-not (Test-Path -LiteralPath $archive -PathType Leaf)) { throw 'Falta la entrega petmin-learn-complete.tar.gz. Genera y verifica el paquete primero.' }
Write-Host '1/2 Subiendo la actualización. Introduce tu contraseña SSH cuando la solicite esta ventana.'
& scp.exe -o StrictHostKeyChecking=yes -P 2222 $archive 'patrick@179.66.140.229:~/petmin-learn-complete.tar.gz'
if ($LASTEXITCODE -ne 0) { throw 'No se completó la subida. No se ejecutó el actualizador.' }
Write-Host '2/2 Actualizando Learn. SSH y sudo pueden solicitar sus contraseñas en esta misma ventana.'
$remoteCommand = 'mkdir -p ~/petmin-learn-complete && tar -xzf ~/petmin-learn-complete.tar.gz -C ~/petmin-learn-complete && sudo bash ~/petmin-learn-complete/update-complete-catalog.sh petmin-iot.duckdns.org'
& ssh.exe -t -o StrictHostKeyChecking=yes -p 2222 'patrick@179.66.140.229' $remoteCommand
if ($LASTEXITCODE -ne 0) { throw 'La publicación no terminó correctamente. Conserva y comparte la salida sin incluir contraseñas.' }
Write-Host 'Actualización finalizada y comprobada por el servidor.'
