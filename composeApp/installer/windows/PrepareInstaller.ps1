param(
    [Parameter(Mandatory = $true)][string]$JdkHome,
    [Parameter(Mandatory = $true)][string]$WixDir,
    [Parameter(Mandatory = $true)][string]$OutputDir
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.IO.Compression
$null = New-Item -ItemType Directory -Force -Path $OutputDir
$OutputDir = (Resolve-Path -LiteralPath $OutputDir).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

# Use this JDK's template so jpackage retains ownership of files, upgrades and uninstall.
# JMOD contains a ZIP archive after its four-byte header.
$jmod = [IO.File]::ReadAllBytes((Join-Path $JdkHome 'jmods/jdk.jpackage.jmod'))
$stream = New-Object IO.MemoryStream(,$jmod[4..($jmod.Length - 1)])
$archive = New-Object IO.Compression.ZipArchive($stream, [IO.Compression.ZipArchiveMode]::Read)
$reader = New-Object IO.StreamReader($archive.GetEntry('classes/jdk/jpackage/internal/resources/main.wxs').Open())
$main = $reader.ReadToEnd()
$reader.Dispose()
$reader = New-Object IO.StreamReader($archive.GetEntry('classes/jdk/jpackage/internal/resources/InstallDirNotEmptyDlg.wxs').Open())
$directoryPrompt = $reader.ReadToEnd().Replace('!(loc.InstallDirNotEmptyDlg_Title)', 'Instalación de Lasso').Replace('!(loc.message.install.dir.exist)', 'La carpeta [INSTALLDIR] ya existe. ¿Quieres instalar Lasso en esa carpeta?')
[IO.File]::WriteAllText((Join-Path $OutputDir 'InstallDirNotEmptyDlg.wxs'), $directoryPrompt, $utf8)
$reader.Dispose()
$archive.Dispose()
$stream.Dispose()
if (-not $main.Contains('<UIRef Id="JpUI"/>')) { throw 'Unsupported jpackage WiX template. Build the Windows installer with JDK 17.' }
$main = $main.Replace('<UIRef Id="JpUI"/>', '<UIRef Id="JpUI"/>' + "`n" + '    <?include $(var.LassoResources)/LassoInstaller.wxi ?>')
$main = $main.Replace('<ComponentGroupRef Id="Files"/>', '<ComponentGroupRef Id="Files"/>' + "`n" + '      <ComponentRef Id="LassoDesktopShortcutCleanup"/>')
$main = $main.Replace('!(loc.MainFeatureTitle)', 'Lasso').Replace('!(loc.DisallowUpgradeErrorMessage)', 'Desinstala la versión anterior de Lasso antes de continuar.').Replace('!(loc.DowngradeErrorMessage)', 'Ya tienes instalada una versión más reciente de Lasso.')
[IO.File]::WriteAllText((Join-Path $OutputDir 'main.wxs'), $main, $utf8)
$overrides = @'
<?xml version="1.0" encoding="utf-8"?>
<Include>
  <?undef JpProductLanguage ?>
  <?define JpProductLanguage = "3082" ?>
  <?define LassoResources = "@RESOURCES@" ?>
  <?undef JpAllowDowngrades ?>
</Include>
'@
[IO.File]::WriteAllText((Join-Path $OutputDir 'overrides.wxi'), $overrides.Replace('@RESOURCES@', $OutputDir), $utf8)
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'LassoInstaller.wxi'), (Join-Path $PSScriptRoot 'Lasso_es.wxl') -Destination $OutputDir

# Build a native WiX custom-action wrapper using the SDK already downloaded by Compose.
$framework = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319'
$sdk = Join-Path $WixDir 'sdk'
$managed = Join-Path $OutputDir 'LassoInstallerActions.dll'
& (Join-Path $framework 'csc.exe') /nologo /target:library /platform:x64 "/out:$managed" "/reference:$sdk/Microsoft.Deployment.WindowsInstaller.dll" (Join-Path $PSScriptRoot 'InstallerActions.cs')
if ($LASTEXITCODE -ne 0) { throw 'Could not compile installer actions.' }
& (Join-Path $sdk 'MakeSfxCA.exe') (Join-Path $OutputDir 'LassoInstallerActions.CA.dll') (Join-Path $sdk 'x64/SfxCA.dll') $managed (Join-Path $PSScriptRoot 'CustomAction.config') (Join-Path $sdk 'Microsoft.Deployment.WindowsInstaller.dll')
if ($LASTEXITCODE -ne 0) { throw 'Could not package installer actions.' }

# Render installer artwork from the existing Lasso assets at WiX's native bitmap sizes.
$resources = Join-Path $PSScriptRoot '../../src/desktopMain/composeResources/drawable'
$wordmark = [Drawing.Image]::FromFile((Join-Path $resources 'lasso_desktop_wordmark.png'))
$mark = [Drawing.Image]::FromFile((Join-Path $PSScriptRoot '../../src/commonMain/composeResources/drawable/lasso_icon_minimal.png'))
$whiteTint = New-Object Drawing.Imaging.ColorMatrix
$whiteTint.Matrix00 = 0; $whiteTint.Matrix11 = 0; $whiteTint.Matrix22 = 0
$whiteTint.Matrix40 = 1; $whiteTint.Matrix41 = 1; $whiteTint.Matrix42 = 1
$whiteImage = New-Object Drawing.Imaging.ImageAttributes
$whiteImage.SetColorMatrix($whiteTint)
foreach ($kind in @('banner', 'dialog')) {
    $height = if ($kind -eq 'banner') { 58 } else { 312 }
    $bitmap = New-Object Drawing.Bitmap(493, $height, [Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $graphics = [Drawing.Graphics]::FromImage($bitmap)
    $graphics.Clear([Drawing.Color]::White)
    $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.SmoothingMode = [Drawing.Drawing2D.SmoothingMode]::AntiAlias
    if ($kind -eq 'banner') {
        # Keep the wordmark's original proportions and center it above the accent line.
        $logoWidth = 100
        $logoHeight = $logoWidth * $wordmark.Height / $wordmark.Width
        $graphics.DrawImage($wordmark, [single]($bitmap.Width - 15 - $logoWidth), [single]((54 - $logoHeight) / 2), [single]$logoWidth, [single]$logoHeight)
        $brush = New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml('#00C9AA'))
        $graphics.FillRectangle($brush, 0, 54, 493, 4)
        $brush.Dispose()
    } else {
        $panel = New-Object Drawing.Rectangle(0, 0, 164, 312)
        $gradient = New-Object Drawing.Drawing2D.LinearGradientBrush($panel, [Drawing.ColorTranslator]::FromHtml('#00C9AA'), [Drawing.ColorTranslator]::FromHtml('#008C7C'), 90)
        $graphics.FillRectangle($gradient, $panel)
        # Exclude the asset's transparent padding so the visible SS is centered.
        $symbolWidth = 120
        $symbolHeight = [int][Math]::Round($symbolWidth * 1050 / 1457)
        $symbolBounds = [Drawing.Rectangle]::new(($panel.Width - $symbolWidth) / 2, ($panel.Height - $symbolHeight) / 2, $symbolWidth, $symbolHeight)
        $graphics.DrawImage($mark, $symbolBounds, 671, 874, 1457, 1050, [Drawing.GraphicsUnit]::Pixel, $whiteImage)
        $gradient.Dispose()
    }
    $bitmap.Save((Join-Path $OutputDir "$kind.bmp"), [Drawing.Imaging.ImageFormat]::Bmp)
    $graphics.Dispose(); $bitmap.Dispose()
}
$wordmark.Dispose(); $mark.Dispose(); $whiteImage.Dispose()
