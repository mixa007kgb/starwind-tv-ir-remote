# Сборка ИК-пульта для STARWIND SW-LED43UA403 (Android 6+, API 23)
$ErrorActionPreference = 'Continue'

$SRC  = $PSScriptRoot
$OUT  = Join-Path $SRC 'build'
# Пути к инструментам можно переопределить переменными окружения,
# иначе берутся значения по умолчанию с машины автора.
if ($env:KGBV_JDK)         { $JDK  = $env:KGBV_JDK }         else { $JDK  = 'D:\AI\tv\jdk-17.0.21+9' }
if ($env:KGBV_BUILD_TOOLS) { $BT   = $env:KGBV_BUILD_TOOLS } else { $BT   = 'D:\AI\tv\sdk\build-tools\android-9' }
if ($env:KGBV_ANDROID_JAR) { $AJAR = $env:KGBV_ANDROID_JAR } else { $AJAR = 'D:\AI\tv\sdk\platform\android-9\android.jar' }
if ($env:KGBV_KEYSTORE)    { $KS   = $env:KGBV_KEYSTORE }    else { $KS   = 'D:\AI\tv\keystore\debug.keystore' }

$javac    = "$JDK\bin\javac.exe"
$javaExe  = "$JDK\bin\java.exe"
$aapt2    = "$BT\aapt2.exe"
$zipalign = "$BT\zipalign.exe"

if (Test-Path $OUT) { Remove-Item $OUT -Recurse -Force }
New-Item -ItemType Directory -Force -Path $OUT | Out-Null
$objDir = "$OUT\obj"
$dexDir = "$OUT\dex"
New-Item -ItemType Directory -Force -Path $objDir | Out-Null
New-Item -ItemType Directory -Force -Path $dexDir | Out-Null

Write-Host "=== 1. aapt2: ресурсы и линковка ==="
$resZip = "$OUT\res.zip"
& $aapt2 compile --dir "$SRC\res" -o $resZip
if (-not (Test-Path $resZip)) { throw "aapt2 compile failed" }
$baseApk = "$OUT\base.apk"
& $aapt2 link -o $baseApk --manifest "$SRC\AndroidManifest.xml" -I $AJAR -R $resZip `
    --min-sdk-version 23 --target-sdk-version 28
if (-not (Test-Path $baseApk)) { throw "aapt2 link failed" }

Write-Host "=== 2. javac ==="
$srcFiles = @(Get-ChildItem "$SRC\src" -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
$javacOut = & $javac '-encoding' 'UTF-8' '-source' '8' '-target' '8' '-nowarn' '-bootclasspath' $AJAR '-d' $objDir @srcFiles 2>&1
$cls = "$objDir\com\misha\kgbremote\MainActivity.class"
if (-not (Test-Path $cls)) {
    $javacOut | ForEach-Object { Write-Host $_ }
    throw "javac failed"
}
Write-Host "   ok"

Write-Host "=== 3. d8 ==="
$classFiles = @(Get-ChildItem $objDir -Recurse -Filter '*.class' | ForEach-Object { $_.FullName })
& $javaExe '-cp' "$BT\lib\*" 'com.android.tools.r8.D8' '--lib' $AJAR '--min-api' '23' '--output' $dexDir @classFiles
if (-not (Test-Path "$dexDir\classes.dex")) { throw "d8 failed" }
Write-Host "   ok"

Write-Host "=== 4. упаковка dex ==="
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$unsigned = "$OUT\unsigned.apk"
Copy-Item $baseApk $unsigned -Force
$zip = [System.IO.Compression.ZipFile]::Open($unsigned, [System.IO.Compression.ZipArchiveMode]::Update)
$entry = $zip.CreateEntry('classes.dex', [System.IO.Compression.CompressionLevel]::Optimal)
$fs = $entry.Open()
$bytes = [System.IO.File]::ReadAllBytes("$dexDir\classes.dex")
$fs.Write($bytes, 0, $bytes.Length)
$fs.Close()
$zip.Dispose()

Write-Host "=== 5. zipalign ==="
$aligned = "$OUT\aligned.apk"
& $zipalign -f 4 $unsigned $aligned
if (-not (Test-Path $aligned)) { throw "zipalign failed" }

Write-Host "=== 6. подпись ==="
$signed = "$OUT\starwind-sw-led43ua403-ir.apk"
& $javaExe -jar "$BT\lib\apksigner.jar" sign --ks $KS --ks-pass pass:android --key-pass pass:android --out $signed $aligned
if (-not (Test-Path $signed)) { throw "apksigner failed" }

Write-Host "=== готово ==="
"APK: $signed  ($([Math]::Round((Get-Item $signed).Length/1KB,1)) КБ)"
