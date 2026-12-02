# Arma la versión para usar en el kiosco: compila la aplicación web y el backend en un solo .jar
# y deja todo en la carpeta "instalacion\".
#
#   powershell -ExecutionPolicy Bypass -File .\empaquetar.ps1
#
# Después: copiar application-local.properties a "instalacion\" (tiene la contraseña de la base y la clave JWT;
# no va dentro del .jar) y ejecutar "instalacion\iniciar.bat". La aplicación queda en http://localhost:8080
$ErrorActionPreference = 'Stop'
$raiz = $PSScriptRoot

Write-Host '1/3 Compilando la aplicación web...'
Push-Location "$raiz\frontend"
try {
    npm run build
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación del frontend' }
} finally { Pop-Location }

Write-Host '2/3 Compilando el backend (con los tests unitarios)...'
Push-Location $raiz
try {
    .\mvnw.cmd -q package
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación del backend' }
} finally { Pop-Location }

Write-Host '3/3 Armando la carpeta instalacion\ ...'
$destino = "$raiz\instalacion"
New-Item -ItemType Directory -Force $destino | Out-Null
# El nombre del jar lleva la versión (EriKiosco-0.9.0.jar): se toma el último que haya en target\.
$jar = Get-ChildItem "$raiz\target\EriKiosco-*.jar" -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) { throw 'No se encontró el .jar en target\' }
Copy-Item $jar.FullName "$destino\EriKiosco.jar" -Force
@'
@echo off
rem Inicia EriKiosco. Dejar esta ventana abierta mientras se usa el sistema.
cd /d "%~dp0"
start "" http://localhost:8080
java -jar EriKiosco.jar
'@ | Out-File -Encoding ascii "$destino\iniciar.bat"

if (-not (Test-Path "$destino\application-local.properties")) {
    Write-Warning "Falta instalacion\application-local.properties (copiala de src\main\resources\)."
}
Write-Host "Listo: $destino"
