# Arma la versión portátil de CL50 para Windows: una carpeta con CL50.exe y Java incluido,
# comprimida en un ZIP. No hace falta instalar Java en la PC donde se use.
# Uso (desde la carpeta cl50):   powershell -ExecutionPolicy Bypass -File empaquetado\armar-portable.ps1
# Requisitos: JDK 25 o más nuevo (trae jpackage). Ver ESPECIFICACION §11.
$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

& .\mvnw.cmd -B -q -DskipTests package
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación' }

$version = '0.1.0'
$entrada = 'target\empaquetado\entrada'
$salida  = 'target\empaquetado\salida'
Remove-Item -Recurse -Force 'target\empaquetado' -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$entrada\lib", $salida | Out-Null
Copy-Item 'target\cl50-*.jar' $entrada
Copy-Item 'target\lib\*.jar' "$entrada\lib"
$jar = (Get-ChildItem "$entrada\cl50-*.jar").Name

# jpackage viene con el JDK. "java" en el PATH puede ser un atajo de Oracle sin jpackage al lado,
# así que se pregunta a Java dónde está instalado.
$javaHome = $env:JAVA_HOME
if (-not $javaHome) {
    $linea = (cmd /c 'java -XshowSettings:properties -version 2>&1') | Where-Object { $_ -match 'java\.home' }
    $javaHome = ($linea -split '=', 2)[1].Trim()
}
$jpackage = Join-Path $javaHome 'bin\jpackage.exe'
if (-not (Test-Path $jpackage)) { throw "No se encontró jpackage en $javaHome (hace falta un JDK 25+)" }

# Módulos: java.se (todo Java estándar: prefs, desktop, xml…) + jdk.unsupported (JavaFX) +
# jdk.localedata: sin él, Java no tiene los formatos en español y los números salen con punto
# decimal (26.902 en vez de 26,902). Se comprueba al final.
# Hasta 3 intentos: dentro de OneDrive, la sincronización a veces bloquea la carpeta un momento.
for ($intento = 1; $intento -le 3; $intento++) {
    Remove-Item -Recurse -Force $salida -ErrorAction SilentlyContinue
    New-Item -ItemType Directory -Force $salida | Out-Null
    & $jpackage --type app-image --name CL50 --app-version $version `
        --vendor 'INTA - Laboratorio de Bioensayos y Garrapatas' `
        --description 'Análisis de bioensayos y diagnóstico de resistencia' `
        --icon 'empaquetado\cl50.ico' `
        --input $entrada --main-jar $jar --main-class ar.gob.inta.cl50.ui.Lanzador `
        --java-options '-Dfile.encoding=UTF-8' `
        --java-options '--enable-native-access=ALL-UNNAMED' `
        --jlink-options '--strip-debug --no-header-files --no-man-pages --strip-native-commands' `
        --add-modules 'java.se,jdk.unsupported,jdk.localedata,jdk.charsets,jdk.crypto.ec,jdk.zipfs,jdk.accessibility' `
        --dest $salida
    if ($LASTEXITCODE -eq 0) { break }
    Write-Host "jpackage falló (intento $intento); se reintenta…"
    Start-Sleep -Seconds 3
}
if ($LASTEXITCODE -ne 0) { throw 'Falló jpackage' }

# Comprobación: el paquete debe escribir los números con coma decimal.
$prueba = Join-Path (Resolve-Path 'target\empaquetado') 'prueba.cl50'
$informe = Join-Path (Resolve-Path 'target\empaquetado') 'prueba.txt'
# CL50.exe es un programa de ventana: PowerShell no lo espera salvo con Start-Process -Wait.
Start-Process "$salida\CL50\CL50.exe" -ArgumentList 'ejemplo', "`"$prueba`"" -Wait -NoNewWindow
Start-Process "$salida\CL50\CL50.exe" -ArgumentList 'analizar', "`"$prueba`"" -Wait -NoNewWindow -RedirectStandardOutput $informe
$texto = Get-Content $informe -Raw -Encoding UTF8
Remove-Item $prueba, $informe -ErrorAction SilentlyContinue
if ($texto -notmatch '26,902') { throw 'El paquete no escribe los números con coma decimal (¿falta jdk.localedata?)' }

Copy-Item 'empaquetado\LEEME.txt' "$salida\CL50\LEEME.txt"
Copy-Item 'docs\MANUAL_USUARIO.pdf' "$salida\CL50\Manual de uso.pdf"
$zip = "target\CL50-$version-windows-portable.zip"
Compress-Archive -Path "$salida\CL50" -DestinationPath $zip -Force
Write-Host "Listo: $zip"
