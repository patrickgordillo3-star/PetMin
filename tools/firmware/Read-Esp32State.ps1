[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^COM[0-9]+$')][string]$Port,
    [ValidateRange(1, 55)][int]$Seconds = 40
)

$ErrorActionPreference = 'Stop'
$reader = [System.IO.Ports.SerialPort]::new($Port, 115200, [System.IO.Ports.Parity]::None, 8, [System.IO.Ports.StopBits]::One)
$reader.DtrEnable = $false
$reader.RtsEnable = $false
$reader.ReadTimeout = 250
$reader.Open()
try {
    $reader.DiscardInBuffer()
    $watch = [Diagnostics.Stopwatch]::StartNew()
    $buffer = ''
    $seen = [Collections.Generic.HashSet[string]]::new()
    $confirmed = $false
    while ($watch.Elapsed.TotalSeconds -lt $Seconds -and -not $confirmed) {
        if ($reader.BytesToRead -gt 0) {
            $chunk = [byte[]]::new(1024)
            try { $readCount = $reader.Read($chunk, 0, [Math]::Min($reader.BytesToRead, $chunk.Length)) }
            catch [TimeoutException] { continue }
            $buffer += [Text.Encoding]::UTF8.GetString($chunk, 0, $readCount)
            if ($buffer.Length -gt 8192) { $buffer = $buffer.Substring($buffer.Length - 8192) }
            $lines = $buffer -split "`n"
            $buffer = $lines[-1]
            for ($lineIndex = 0; $lineIndex -lt $lines.Length - 1; $lineIndex++) {
                $line = $lines[$lineIndex].Trim()
                if ($line.Length -gt 1024 -or $line.Contains([char]0)) { continue }
                if ($line.StartsWith('{')) {
                    try {
                        $state = $line | ConvertFrom-Json
                        if ($state.deviceId -eq 'esp32-001') {
                            [pscustomobject]@{
                                firmware = $state.firmwareVersion
                                servoEnabled = $state.servoEnabled
                                timed = $state.supportsTimedOpen
                                scheduled = $state.supportsScheduledFeeding
                                challenge = $state.supportsChallengeFeeding
                                maxOpenMs = $state.maxOpenMs
                                hasPlan = -not [string]::IsNullOrEmpty($state.scheduleVersion)
                            } | ConvertTo-Json -Compress
                            $confirmed = $true
                        }
                    } catch { }
                } elseif ($line -match '^(TLS error:|Error MQTT, codigo:|MQTT conectado|Esperando WiFi|Servo deshabilitado|WiFiManager: portal)' -and $seen.Count -lt 12 -and $seen.Add($line)) {
                    Write-Output $line
                }
            }
        }
        Start-Sleep -Milliseconds 100
    }
    if (-not $confirmed) { Write-Output 'No complete device state received in this interval.' }
} finally {
    $reader.Close()
    $reader.Dispose()
}
