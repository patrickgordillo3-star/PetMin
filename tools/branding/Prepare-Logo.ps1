[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$source = Join-Path $projectRoot 'app/src/main/res/drawable-nodpi/petmin_logo.png'
$work = Join-Path $projectRoot 'build/branding'
New-Item -ItemType Directory -Force -Path $work | Out-Null
Add-Type -AssemblyName System.Drawing
$mask = Join-Path $work 'logo-symbol.mask'
$image = [System.Drawing.Bitmap]::new($source)
try {
    # Only the symbol; the original file is not rewritten.
    $left = [int][Math]::Floor($image.Width * .20)
    $top = [int][Math]::Floor($image.Height * .11)
    $width = [int][Math]::Floor($image.Width * .61)
    $height = [int][Math]::Floor($image.Height * .53)
    $pixels = [byte[]]::new($width * $height)
    for ($y = 0; $y -lt $height; $y++) {
        for ($x = 0; $x -lt $width; $x++) {
            $color = $image.GetPixel($left + $x, $top + $y)
            if ($color.A -gt 127 -and $color.R -lt 245 -and $color.B -gt ($color.R + 8)) { $pixels[$y * $width + $x] = 1 }
        }
    }
    [IO.File]::WriteAllBytes($mask, $pixels)
} finally { $image.Dispose() }
$dimensions = @($width, $height)
& python (Join-Path $PSScriptRoot 'trace_logo_symbol.py') $mask $dimensions[0] $dimensions[1] (Join-Path $projectRoot 'app/src/main/res/drawable/ic_notification_petmin.xml')
if ($LASTEXITCODE -ne 0) { throw 'No se pudo convertir el simbolo al formato vectorial de Android.' }
