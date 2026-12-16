# Tai va giai nen Portable Eclipse Temurin JDK 21 vao .tools\jdk (khong can quyen Admin).
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$toolsDir = $env:SHOESTORE_TOOLS_DIR
if (-not $toolsDir) {
    throw "Thieu bien moi truong SHOESTORE_TOOLS_DIR."
}
$arch = if ($env:SHOESTORE_ARCH) { $env:SHOESTORE_ARCH } else { "x64" }
$osName = if ($env:SHOESTORE_OS) { $env:SHOESTORE_OS } else { "windows" }
$javacName = if ($osName -eq "windows") { "javac.exe" } else { "javac" }

$targetJdk = Join-Path $toolsDir "jdk"
$targetJavac = Join-Path (Join-Path $targetJdk "bin") $javacName
if (Test-Path -LiteralPath $targetJavac -PathType Leaf) {
    Write-Host "[OK] Da co san Portable JDK 21 tai: $targetJdk"
    exit 0
}

New-Item -ItemType Directory -Path $toolsDir -Force | Out-Null
$url = "https://api.adoptium.net/v3/binary/latest/21/ga/$osName/$arch/jdk/hotspot/normal/eclipse?project=jdk"
$zipPath = Join-Path $toolsDir "temurin-jdk21-$osName-$arch.zip"
$extractTmp = Join-Path $toolsDir "_extract_tmp"

if (Test-Path -LiteralPath $zipPath) { Remove-Item -LiteralPath $zipPath -Force }
if (Test-Path -LiteralPath $extractTmp) { Remove-Item -LiteralPath $extractTmp -Recurse -Force }

try {
    Write-Host "[INFO] Dang tai Eclipse Temurin JDK 21 ($osName/$arch, ~200 MB) tu Adoptium..."
    $downloaded = $false
    $curlCmd = Get-Command "curl.exe" -ErrorAction SilentlyContinue
    if ($curlCmd) {
        & $curlCmd.Source -fL --retry 3 -o $zipPath $url
        if ($LASTEXITCODE -eq 0 -and (Test-Path -LiteralPath $zipPath)) {
            $downloaded = $true
        }
    }
    if (-not $downloaded) {
        [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest -Uri $url -OutFile $zipPath -UseBasicParsing
    }

    $zipInfo = Get-Item -LiteralPath $zipPath
    if ($zipInfo.Length -lt 50MB) {
        throw "Tep tai ve qua nho ($($zipInfo.Length) byte), vui long kiem tra ket noi Internet."
    }

    Write-Host "[INFO] Dang giai nen Portable JDK 21 vao $targetJdk ..."
    New-Item -ItemType Directory -Path $extractTmp -Force | Out-Null
    try {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        [System.IO.Compression.ZipFile]::ExtractToDirectory($zipPath, $extractTmp)
    } catch {
        if (Test-Path -LiteralPath $extractTmp) { Remove-Item -LiteralPath $extractTmp -Recurse -Force }
        Expand-Archive -LiteralPath $zipPath -DestinationPath $extractTmp -Force
    }

    $innerDir = Get-ChildItem -LiteralPath $extractTmp -Directory | Where-Object {
        Test-Path -LiteralPath (Join-Path (Join-Path $_.FullName "bin") $javacName) -PathType Leaf
    } | Select-Object -First 1

    if (-not $innerDir) {
        throw "Khong tim thay bin/$javacName sau khi giai nen goi JDK 21."
    }

    if (Test-Path -LiteralPath $targetJdk) {
        Remove-Item -LiteralPath $targetJdk -Recurse -Force
    }
    Move-Item -LiteralPath $innerDir.FullName -Destination $targetJdk
    if (-not (Test-Path -LiteralPath $targetJavac -PathType Leaf)) {
        throw "Giai nen JDK 21 khong hoan tat: thieu $targetJavac"
    }
    Write-Host "[OK] Da cai dat Portable JDK 21 tai: $targetJdk"
} finally {
    if (Test-Path -LiteralPath $zipPath) {
        Remove-Item -LiteralPath $zipPath -Force -ErrorAction SilentlyContinue
    }
    if (Test-Path -LiteralPath $extractTmp) {
        Remove-Item -LiteralPath $extractTmp -Recurse -Force -ErrorAction SilentlyContinue
    }
}
