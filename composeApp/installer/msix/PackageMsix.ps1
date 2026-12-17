param(
    [Parameter(Mandatory = $true)][string]$AppImage,
    [Parameter(Mandatory = $true)][string]$Version,
    [Parameter(Mandatory = $true)][string]$OutputDir,
    [string]$MakeAppxPath = $env:MAKEAPPX_PATH
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

# Keep the Store-only fourth component at zero; derive the release from Gradle.
if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw 'Expected a three-component desktop version.' }
$packageVersion = "$Version.0"
$AppImage = (Resolve-Path -LiteralPath $AppImage).Path
if (-not (Test-Path -LiteralPath (Join-Path $AppImage 'Lasso.exe'))) { throw 'Build createDistributable first.' }
# The bundled runtime and launcher must match the manifest architecture.
$launcher = [IO.File]::ReadAllBytes((Join-Path $AppImage 'Lasso.exe'))
$peOffset = [BitConverter]::ToInt32($launcher, 0x3c)
if ([BitConverter]::ToUInt16($launcher, $peOffset + 4) -ne 0x8664) { throw 'MSIX currently supports the x64 desktop build only.' }

if (-not $MakeAppxPath) {
    $sdkRoots = @(
        (Join-Path ${env:ProgramFiles(x86)} 'Windows Kits/10/bin'),
        (Join-Path $PSScriptRoot '../../build/tools/windows-sdk')
    )
    $candidates = foreach ($sdkRoot in $sdkRoots) {
        if (Test-Path -LiteralPath $sdkRoot) {
            Get-ChildItem -LiteralPath $sdkRoot -Recurse -Filter makeappx.exe |
                Where-Object { $_.Directory.Name -eq 'x64' }
        }
    }
    $MakeAppxPath = $candidates | Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $MakeAppxPath -or -not (Test-Path -LiteralPath $MakeAppxPath)) {
    throw 'Install the Windows SDK (MSIX tools), or set MAKEAPPX_PATH to its x64 makeappx.exe.'
}
$MakePriPath = Join-Path (Split-Path -Parent $MakeAppxPath) 'makepri.exe'
if (-not (Test-Path -LiteralPath $MakePriPath)) {
    throw 'The Windows SDK must include makepri.exe alongside makeappx.exe to index icon variants.'
}

New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
$OutputDir = (Resolve-Path -LiteralPath $OutputDir).Path
# Unique staging avoids stale files and never deletes an existing app image.
$stage = Join-Path $OutputDir ('staging-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path (Join-Path $stage 'Assets') -Force | Out-Null
Copy-Item -LiteralPath $AppImage -Destination (Join-Path $stage 'Lasso') -Recurse
$manifest = [IO.File]::ReadAllText((Join-Path $PSScriptRoot 'AppxManifest.xml')).Replace('@VERSION@', $packageVersion)
[IO.File]::WriteAllText((Join-Path $stage 'AppxManifest.xml'), $manifest, [Text.UTF8Encoding]::new($false))

# Resize the existing app artwork without changing its proportions.
$iconPath = Join-Path $PSScriptRoot '../../src/desktopMain/composeResources/drawable/lasso_app_icon.png'
$icon = [Drawing.Image]::FromFile([IO.Path]::GetFullPath($iconPath))
try {
    $assets = @(
        @{ Name = 'StoreLogo'; Size = 50 },
        @{ Name = 'Square44x44Logo'; Size = 44 },
        @{ Name = 'Square150x150Logo'; Size = 150 }
    )
    # Base PNGs cover 100%; additional scales keep Start tiles sharp at higher DPI.
    foreach ($scale in @(125, 150, 200, 400)) {
        foreach ($base in @(@{ Name = 'StoreLogo'; Size = 50 }, @{ Name = 'Square44x44Logo'; Size = 44 }, @{ Name = 'Square150x150Logo'; Size = 150 })) {
            $assets += @{ Name = "$($base.Name).scale-$scale"; Size = [int][Math]::Ceiling($base.Size * $scale / 100) }
        }
    }
    # Windows uses these for taskbar and app-list icons. Unplated variants prevent
    # Windows from drawing an accent-colored square behind the circular artwork.
    foreach ($size in @(16, 20, 24, 32, 40, 44, 48, 64, 96, 256)) {
        foreach ($suffix in @('', '_altform-unplated', '_altform-lightunplated')) {
            $assets += @{ Name = "Square44x44Logo.targetsize-$size$suffix"; Size = $size }
        }
    }
    foreach ($asset in $assets) {
        $bitmap = [Drawing.Bitmap]::new($asset.Size, $asset.Size)
        $graphics = [Drawing.Graphics]::FromImage($bitmap)
        try {
            $graphics.Clear([Drawing.Color]::Transparent)
            $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $scale = [Math]::Min($asset.Size / $icon.Width, $asset.Size / $icon.Height)
            $width = [single]($icon.Width * $scale)
            $height = [single]($icon.Height * $scale)
            $graphics.DrawImage($icon, [single](($asset.Size - $width) / 2), [single](($asset.Size - $height) / 2), $width, $height)
            $bitmap.Save((Join-Path $stage ('Assets/' + $asset.Name + '.png')), [Drawing.Imaging.ImageFormat]::Png)
        } finally {
            $graphics.Dispose()
            $bitmap.Dispose()
        }
    }
} finally {
    $icon.Dispose()
}

# Asset qualifiers only take effect when registered in the package resource index.
$priConfig = Join-Path $OutputDir ('priconfig-' + [Guid]::NewGuid().ToString('N') + '.xml')
& $MakePriPath createconfig /cf $priConfig /dq es-MX /o
if ($LASTEXITCODE -ne 0) { throw 'MakePri could not create the resource configuration.' }
# This is a single MSIX, not a bundle with separate scale/language resource packs.
[xml]$priSettings = [IO.File]::ReadAllText($priConfig)
$null = $priSettings.resources.RemoveChild($priSettings.resources.packaging)
$priSettings.Save($priConfig)
& $MakePriPath new /pr $stage /cf $priConfig /mn (Join-Path $stage 'AppxManifest.xml') /of (Join-Path $stage 'resources.pri') /o
if ($LASTEXITCODE -ne 0) { throw 'MakePri could not index the package icon variants.' }

$packagePath = Join-Path $OutputDir "Lasso-$packageVersion-x64.msix"
# MakeAppx performs manifest and package validation; do not disable it with /nv.
& $MakeAppxPath pack /d $stage /p $packagePath /o
if ($LASTEXITCODE -ne 0) { throw "MakeAppx failed with exit code $LASTEXITCODE. Staging retained at $stage" }
Write-Host "Store upload package (unsigned): $packagePath"
Write-Host "Package staging for inspection: $stage"
