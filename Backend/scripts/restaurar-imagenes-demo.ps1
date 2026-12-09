<#
.SYNOPSIS
Restaura las imágenes de demostración de propuestas en el almacenamiento del backend.

.DESCRIPTION
Copia Backend/seed/imagenes hacia <ALMAVOTA_UPLOAD_DIR>/imagenes conservando los nombres UUID.
Solo copia los archivos que faltan: nunca sobrescribe ni elimina. Es idempotente.
Si ALMAVOTA_UPLOAD_DIR no está definida se usa "uploads", relativo al directorio Backend
(el mismo valor predeterminado que usa Spring Boot al iniciarse desde Backend).

.PARAMETER Destino
Directorio base de uploads (equivale a ALMAVOTA_UPLOAD_DIR). Tiene prioridad sobre la variable.

.PARAMETER Origen
Carpeta con las imágenes iniciales. Por defecto Backend/seed/imagenes.

.EXAMPLE
.\scripts\restaurar-imagenes-demo.ps1
.\scripts\restaurar-imagenes-demo.ps1 -Destino D:\almavota-datos
#>
[CmdletBinding()]
param(
    [string]$Destino,
    [string]$Origen
)

$ErrorActionPreference = 'Stop'
$backend = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

if (-not $Origen) { $Origen = Join-Path $backend 'seed\imagenes' }
if (-not $Destino) { $Destino = $env:ALMAVOTA_UPLOAD_DIR }
if (-not $Destino) { $Destino = 'uploads' }
if (-not [System.IO.Path]::IsPathRooted($Destino)) { $Destino = Join-Path $backend $Destino }
$Destino = [System.IO.Path]::GetFullPath($Destino)
$destinoImagenes = Join-Path $Destino 'imagenes'

if (-not (Test-Path -LiteralPath $Origen -PathType Container)) {
    Write-Error "No existe la carpeta de origen: $Origen"
    exit 1
}

$archivos = @(Get-ChildItem -LiteralPath $Origen -File)
Write-Host "Origen : $Origen ($($archivos.Count) archivos)"
Write-Host "Destino: $destinoImagenes"

New-Item -ItemType Directory -Force -Path $destinoImagenes | Out-Null

$copiados = 0; $existentes = 0; $errores = 0
foreach ($archivo in $archivos) {
    $objetivo = Join-Path $destinoImagenes $archivo.Name
    try {
        if (Test-Path -LiteralPath $objetivo) {
            $existentes++
            continue
        }
        Copy-Item -LiteralPath $archivo.FullName -Destination $objetivo
        $hashOrigen = (Get-FileHash -LiteralPath $archivo.FullName -Algorithm SHA256).Hash
        $hashCopia = (Get-FileHash -LiteralPath $objetivo -Algorithm SHA256).Hash
        if ($hashOrigen -ne $hashCopia) {
            throw "La copia de $($archivo.Name) no coincide con el original."
        }
        $copiados++
    } catch {
        $errores++
        Write-Warning $_.Exception.Message
    }
}

Write-Host "Copiados: $copiados | Ya presentes (no se tocaron): $existentes | Errores: $errores"
if ($errores -gt 0) { exit 1 }
