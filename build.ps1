[CmdletBinding()]
param(
    [switch]$Install,
    [string]$Keystore = '',
    [string]$KsPass = '',
    [string]$KeyAlias = 'btguard'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$app = Join-Path $root 'app'
$build = Join-Path $root 'build'
$out = Join-Path $root 'out'
$docs = Join-Path $root 'docs'
$javaHome = 'C:\Program Files\Zulu\zulu-17'
$javac = Join-Path $javaHome 'bin\javac.exe'
$java = Join-Path $javaHome 'bin\java.exe'
$jar = Join-Path $javaHome 'bin\jar.exe'
$keytool = Join-Path $javaHome 'bin\keytool.exe'
$androidJar = 'D:\harness\ref\sdk\android-11\android.jar'
$bt = 'D:\harness\android-tools\bt\android-14'
$aapt2 = Join-Path $bt 'aapt2.exe'
$aapt = Join-Path $bt 'aapt.exe'
$d8 = Join-Path $bt 'd8.bat'
$zipalign = Join-Path $bt 'zipalign.exe'
$apksigner = Join-Path $bt 'apksigner.bat'
$adb = 'D:\harness\android-tools\platform-tools\adb.exe'
$manifest = Join-Path $app 'AndroidManifest.xml'
$resDir = Join-Path $app 'res'
$srcDir = Join-Path $app 'src'
$iconSource = Join-Path $root 'tools\icon-source.jpg'
$versionCode = 4
$versionName = '1.2fix'
$apkName = 'nekowear-1.2fix.apk'

if ([string]::IsNullOrEmpty($Keystore)) {
    $Keystore = Join-Path $root 'btguard.jks'
}
if ([string]::IsNullOrEmpty($KsPass)) {
    $KsPass = $env:BTGUARD_KS_PASS
}
if ([string]::IsNullOrEmpty($KsPass)) {
    throw 'Signing password not set. Pass -KsPass <password> or set the BTGUARD_KS_PASS environment variable.'
}

function Invoke-Native {
    param(
        [string]$Exe,
        [string[]]$ToolArgs,
        [switch]$AllowFail
    )
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $Exe @ToolArgs
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prev
    }
    if (-not $AllowFail -and $code -ne 0) {
        throw "Command failed ($code): $Exe $($ToolArgs -join ' ')"
    }
    return $code
}

function Section([string]$text) {
    Write-Host ""
    Write-Host "=== $text ===" -ForegroundColor Cyan
}

$env:JAVA_HOME = $javaHome
$env:Path = (Join-Path $javaHome 'bin') + ';' + $env:Path

foreach ($tool in @($javac, $java, $jar, $keytool, $androidJar, $aapt2, $aapt, $d8, $zipalign, $apksigner)) {
    if (-not (Test-Path $tool)) {
        throw "Missing build dependency: $tool"
    }
}
if (-not (Test-Path $iconSource)) {
    throw "Missing icon source: $iconSource"
}

New-Item -ItemType Directory -Force -Path $out, $docs | Out-Null

Section '1) Clean build directory'
if (Test-Path $build) {
    Remove-Item $build -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $build, (Join-Path $build 'gen'), (Join-Path $build 'classes'), (Join-Path $build 'dex') | Out-Null

Section '2) Signing key and launcher icons'
if (-not (Test-Path $Keystore)) {
    Invoke-Native -Exe $keytool -ToolArgs @(
        '-genkeypair', '-v', '-keystore', $Keystore, '-alias', $KeyAlias,
        '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000',
        '-storepass', $KsPass, '-keypass', $KsPass,
        '-dname', 'CN=NekoWear, OU=Personal, O=Personal, L=Local, ST=Local, C=CN'
    ) | Out-Null
}
$iconOut = Join-Path $build 'tools'
New-Item -ItemType Directory -Force -Path $iconOut | Out-Null
Invoke-Native -Exe $javac -ToolArgs @(
    '-encoding', 'UTF-8', '-d', $iconOut, (Join-Path $root 'tools\IconGen.java')
) | Out-Null
Invoke-Native -Exe $java -ToolArgs @(
    '-Djava.awt.headless=true', '-cp', $iconOut, 'IconGen',
    $resDir, (Join-Path $docs 'icon.png'), $iconSource
) | Out-Null

Section '3) Compile resources'
$compiled = Join-Path $build 'resources.zip'
Invoke-Native -Exe $aapt2 -ToolArgs @('compile', '--dir', $resDir, '-o', $compiled) | Out-Null

$unsigned = Join-Path $build 'app-unsigned.apk'
Invoke-Native -Exe $aapt2 -ToolArgs @(
    'link', '-o', $unsigned, '-I', $androidJar, '--manifest', $manifest,
    '--java', (Join-Path $build 'gen'), '--auto-add-overlay',
    '--min-sdk-version', '26', '--target-sdk-version', '30',
    '--version-code', "$versionCode", '--version-name', $versionName, $compiled
) | Out-Null

Section '4) Compile Java'
$sources = @()
$sources += Get-ChildItem -Path $srcDir -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
$sources += Get-ChildItem -Path (Join-Path $build 'gen') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
$sourceList = Join-Path $build 'sources.txt'
[System.IO.File]::WriteAllLines($sourceList, $sources, (New-Object System.Text.UTF8Encoding($false)))
Invoke-Native -Exe $javac -ToolArgs @(
    '-Xlint:-options', '-encoding', 'UTF-8', '-source', '8', '-target', '8',
    '-bootclasspath', $androidJar, '-d', (Join-Path $build 'classes'), "@$sourceList"
) | Out-Null

Section '5) Convert classes to dex'
$classesJar = Join-Path $build 'classes.jar'
Invoke-Native -Exe $jar -ToolArgs @('cf', $classesJar, '-C', (Join-Path $build 'classes'), '.') | Out-Null
Invoke-Native -Exe $d8 -ToolArgs @(
    '--lib', $androidJar, '--min-api', '26', '--output', (Join-Path $build 'dex'), $classesJar
) | Out-Null
$dexFile = Join-Path $build 'dex\classes.dex'
if (-not (Test-Path $dexFile)) {
    throw 'd8 did not produce classes.dex'
}

Section '6) Add classes.dex and zipalign'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($unsigned, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    $entry = $zip.CreateEntry('classes.dex', [System.IO.Compression.CompressionLevel]::Optimal)
    $inputStream = [System.IO.File]::OpenRead($dexFile)
    $outputStream = $entry.Open()
    try {
        $inputStream.CopyTo($outputStream)
    } finally {
        $outputStream.Dispose()
        $inputStream.Dispose()
    }
} finally {
    $zip.Dispose()
}
$aligned = Join-Path $build 'app-aligned.apk'
Invoke-Native -Exe $zipalign -ToolArgs @('-f', '-p', '4', $unsigned, $aligned) | Out-Null

Section '7) Sign'
$signed = Join-Path $out $apkName
Invoke-Native -Exe $apksigner -ToolArgs @(
    'sign', '--ks', $Keystore, '--ks-key-alias', $KeyAlias,
    '--ks-pass', "pass:$KsPass", '--key-pass', "pass:$KsPass",
    '--v1-signing-enabled', 'true', '--v2-signing-enabled', 'true', '--v3-signing-enabled', 'true',
    '--out', $signed, $aligned
) | Out-Null

Section '8) Verify'
Invoke-Native -Exe $apksigner -ToolArgs @('verify', '--verbose', $signed) | Out-Host
$badging = & $aapt dump badging $signed 2>$null
$badgingText = ($badging | Out-String)
Write-Host ('package : ' + [regex]::Match($badgingText, "package: name='([^']*)'").Groups[1].Value)
Write-Host ('label   : ' + [regex]::Match($badgingText, "application-label:'([^']*)'").Groups[1].Value)
Write-Host ('size    : {0:N0} bytes' -f (Get-Item $signed).Length)
Write-Host ('APK     : ' + $signed) -ForegroundColor Green

if ($Install) {
    Section '9) Install on watch'
    Invoke-Native -Exe $adb -ToolArgs @('install', '-r', $signed) | Out-Host
}
