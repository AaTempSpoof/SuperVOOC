param(
    [Parameter(Mandatory = $true)] [string] $XposedApiJar,
    [string] $SdkRoot = 'D:\AtsTools\android-sdk',
    [string] $DebugKeystore = (Join-Path $env:USERPROFILE '.android\debug.keystore')
)

$ErrorActionPreference = 'Stop'

function Invoke-BuildTool([string] $Tool, [string[]] $Arguments) {
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Build tool exited with code ${LASTEXITCODE}: $Tool"
    }
}

$buildTools = Join-Path $SdkRoot 'build-tools\37.0.0'
$androidJar = (Resolve-Path -LiteralPath (Join-Path $SdkRoot 'platforms\android-37.0\android.jar')).ProviderPath
$xposedJar = (Resolve-Path -LiteralPath $XposedApiJar).ProviderPath
$keystore = (Resolve-Path -LiteralPath $DebugKeystore).ProviderPath
$output = Join-Path $PSScriptRoot 'SuperVOOC-v1.0.1.apk'
$stage = Join-Path ([IO.Path]::GetTempPath()) ('supervooc-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $stage | Out-Null

try {
    # Windows aapt2 can fail to open paths containing Chinese characters.
    $main = Join-Path $stage 'main'
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'src') -Destination $main -Recurse
    $manifest = Join-Path $main 'AndroidManifest.xml'
    $assets = Join-Path $main 'assets'
    $resources = Join-Path $main 'res'
    $sources = @(Get-ChildItem -LiteralPath (Join-Path $main 'java') -Filter '*.java' -Recurse -File | ForEach-Object FullName)
    $classes = Join-Path $stage 'classes'
    $dex = Join-Path $stage 'dex'
    New-Item -ItemType Directory -Path $classes, $dex | Out-Null
    $compiled = Join-Path $stage 'compiled.jar'
    $flatResources = Join-Path $stage 'resources.zip'
    $unaligned = Join-Path $stage 'unaligned.apk'
    $unsigned = Join-Path $stage 'unsigned.apk'
    $signed = Join-Path $stage 'signed.apk'

    Invoke-BuildTool 'javac.exe' (@('--release', '8', '-encoding', 'UTF-8', '-cp', "$androidJar;$xposedJar", '-d', $classes) + $sources)
    Invoke-BuildTool 'jar.exe' @('cf', $compiled, '-C', $classes, '.')
    Invoke-BuildTool (Join-Path $buildTools 'd8.bat') @('--min-api', '28', '--lib', $androidJar, '--classpath', $xposedJar, '--output', $dex, $compiled)
    Invoke-BuildTool (Join-Path $buildTools 'aapt2.exe') @('compile', '--dir', $resources, '-o', $flatResources)
    Invoke-BuildTool (Join-Path $buildTools 'aapt2.exe') @('link', '-I', $androidJar, '--manifest', $manifest, '-A', $assets, '-o', $unaligned, $flatResources)

    Add-Type -AssemblyName System.IO.Compression,System.IO.Compression.FileSystem
    $apk = [IO.Compression.ZipFile]::Open($unaligned, [IO.Compression.ZipArchiveMode]::Update)
    try {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $apk, (Join-Path $dex 'classes.dex'), 'classes.dex', [IO.Compression.CompressionLevel]::NoCompression) | Out-Null
    } finally {
        $apk.Dispose()
    }

    $zipalign = Join-Path $buildTools 'zipalign.exe'
    $apksigner = Join-Path $buildTools 'apksigner.bat'
    Invoke-BuildTool $zipalign @('-f', '4', $unaligned, $unsigned)
    Invoke-BuildTool $apksigner @('sign', '--ks', $keystore, '--ks-key-alias', 'androiddebugkey',
        '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--v4-signing-enabled', 'false', '--out', $signed, $unsigned)
    Invoke-BuildTool $apksigner @('verify', '--verbose', $signed)
    Invoke-BuildTool $zipalign @('-c', '4', $signed)

    Copy-Item -LiteralPath $signed -Destination $output
    Get-FileHash -LiteralPath $output -Algorithm SHA256
} finally {
    $stageItem = Get-Item -LiteralPath $stage -Force
    if ($stageItem.FullName -eq $stage -and -not ($stageItem.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        Remove-Item -LiteralPath $stage -Recurse -Force
    }
}
