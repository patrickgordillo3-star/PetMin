[CmdletBinding()]
param(
    [string]$ArduinoRoot = '',
    [string]$Fqbn = 'esp32:esp32:esp32',
    [string]$CliPath = '',
    [string]$ConfigFile = '',
    [switch]$VerifyScheduler
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
if (-not $ArduinoRoot) {
    $ArduinoRoot = Join-Path (Split-Path $projectRoot -Parent) 'Arduino'
}
$ArduinoRoot = (Resolve-Path -LiteralPath $ArduinoRoot).Path
$sketchPath = Join-Path $ArduinoRoot 'sketch_sep26a'
foreach ($name in @('sketch_sep26a.ino', 'servo_config.h', 'secrets.h')) {
    if (-not (Test-Path -LiteralPath (Join-Path $sketchPath $name) -PathType Leaf)) {
        throw "Falta $name en $sketchPath. Para credenciales, usa secrets.h.example como referencia local."
    }
}
$librariesPath = Join-Path $ArduinoRoot 'libraries'
if (-not (Test-Path -LiteralPath $librariesPath -PathType Container)) {
    throw "No se encontro la carpeta de librerias: $librariesPath"
}
if (-not (Test-Path -LiteralPath (Join-Path $librariesPath 'WiFiManager/WiFiManager.h') -PathType Leaf)) {
    throw 'Falta WiFiManager de tzapu en Arduino/libraries/WiFiManager. Instalalo desde el gestor de librerias de Arduino IDE.'
}
if (-not $CliPath) {
    $command = Get-Command arduino-cli -ErrorAction SilentlyContinue
    if ($command) { $CliPath = $command.Source }
    else { $CliPath = Join-Path $env:ProgramFiles 'Arduino IDE/resources/app/lib/backend/resources/arduino-cli.exe' }
}
if (-not (Test-Path -LiteralPath $CliPath -PathType Leaf)) {
    throw 'No se encontro Arduino CLI. Instala Arduino IDE o indica -CliPath.'
}
if (-not $ConfigFile) {
    $userConfig = Join-Path $env:USERPROFILE '.arduinoIDE/arduino-cli.yaml'
    if (Test-Path -LiteralPath $userConfig -PathType Leaf) { $ConfigFile = $userConfig }
}
$buildPath = Join-Path $projectRoot 'build/esp32'
$arguments = @('compile', '--fqbn', $Fqbn, '--libraries', $librariesPath, '--build-path', $buildPath)
if ($VerifyScheduler) { $arguments += @('--build-property', 'compiler.cpp.extra_flags=-DPETMIN_VERIFY_SCHEDULER') }
if ($ConfigFile) {
    $arguments += @('--config-file', (Resolve-Path -LiteralPath $ConfigFile).Path)
}
$arguments += $sketchPath
Write-Host "Compilando $sketchPath para $Fqbn"
& $CliPath @arguments
if ($LASTEXITCODE -ne 0) { throw "La compilacion ESP32 fallo con codigo $LASTEXITCODE." }
Write-Host "Firmware compilado en $buildPath. No se cargo en la placa."
