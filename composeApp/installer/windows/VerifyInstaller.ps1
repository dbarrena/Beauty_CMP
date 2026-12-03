param(
    [Parameter(Mandatory = $true)][string]$Msi,
    [Parameter(Mandatory = $true)][string]$WixDir,
    [Parameter(Mandatory = $true)][string]$ActionsDll,
    [Parameter(Mandatory = $true)][string]$OutputDir
)
$ErrorActionPreference = 'Stop'
Add-Type -Path (Join-Path $WixDir 'sdk/Microsoft.Deployment.WindowsInstaller.dll')
$Msi = (Resolve-Path -LiteralPath $Msi).Path
$ActionsDll = (Resolve-Path -LiteralPath $ActionsDll).Path
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class NativeInstallerAction {
    [DllImport("kernel32", CharSet=CharSet.Unicode, SetLastError=true)]
    private static extern IntPtr LoadLibrary(string path);
    [DllImport("kernel32", CharSet=CharSet.Ansi, SetLastError=true)]
    private static extern IntPtr GetProcAddress(IntPtr module, string name);
    [UnmanagedFunctionPointer(CallingConvention.StdCall)]
    private delegate uint Entry(IntPtr session);
    public static uint Invoke(string dll, IntPtr session) {
        IntPtr module = LoadLibrary(dll);
        if (module == IntPtr.Zero) throw new System.ComponentModel.Win32Exception();
        IntPtr address = GetProcAddress(module, "CompleteInstallation");
        if (address == IntPtr.Zero) throw new System.ComponentModel.Win32Exception();
        return ((Entry)Marshal.GetDelegateForFunctionPointer(address, typeof(Entry)))(session);
    }
}
'@
$null = New-Item -ItemType Directory -Force -Path $OutputDir
$OutputDir = (Resolve-Path -LiteralPath $OutputDir).Path
[Microsoft.Deployment.WindowsInstaller.Installer]::EnableLog([Microsoft.Deployment.WindowsInstaller.InstallLogModes]::Verbose -bor [Microsoft.Deployment.WindowsInstaller.InstallLogModes]::Info -bor [Microsoft.Deployment.WindowsInstaller.InstallLogModes]::Error -bor [Microsoft.Deployment.WindowsInstaller.InstallLogModes]::Warning -bor [Microsoft.Deployment.WindowsInstaller.InstallLogModes]::ActionStart -bor [Microsoft.Deployment.WindowsInstaller.InstallLogModes]::ActionData, (Join-Path $OutputDir 'actions.log'))
$database = New-Object Microsoft.Deployment.WindowsInstaller.Database($Msi, [Microsoft.Deployment.WindowsInstaller.DatabaseOpenMode]::ReadOnly)
try {
    $language = $database.ExecuteScalar('SELECT `Value` FROM `Property` WHERE `Property` = ''ProductLanguage''')
    if ($language -ne '3082') { throw "Unexpected installer language: $language" }
    $success = $database.ExecuteScalar('SELECT `Sequence` FROM `InstallUISequence` WHERE `Action` = ''LassoExitDialog''')
    if ($success -ne -1) { throw 'The custom completion page is not the success page.' }
    foreach ($control in @('DesktopShortcut', 'LaunchLasso')) {
        $type = $database.ExecuteScalar("SELECT ``Type`` FROM ``Control`` WHERE ``Dialog_`` = 'LassoExitDialog' AND ``Control`` = '$control'")
        if ($type -ne 'CheckBox') { throw "Missing completion checkbox: $control" }
    }
    $cleanup = $database.ExecuteScalar('SELECT `FileName` FROM `RemoveFile` WHERE `FileKey` = ''RemoveLassoDesktopShortcut''')
    if ($cleanup -ne 'Lasso.lnk') { throw 'Desktop shortcut uninstall cleanup is missing.' }
} finally { $database.Dispose() }

# Run the built native action export in-process against a disposable launcher and desktop.
# This opens an MSI session without executing an installation or modifying product registration.
$compiler = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319/csc.exe'
$source = Join-Path $OutputDir 'Launcher.cs'
[IO.File]::WriteAllText($source, 'using System; using System.IO; class Launcher { static void Main() { File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "launched.txt"), "launched"); } }')
[Microsoft.Deployment.WindowsInstaller.Installer]::SetInternalUI([Microsoft.Deployment.WindowsInstaller.InstallUIOptions]::Silent) | Out-Null
foreach ($shortcut in @(0, 1)) {
    foreach ($launch in @(0, 1)) {
        $directory = Join-Path $OutputDir ("case-$shortcut-$launch-" + [guid]::NewGuid().ToString('N'))
        $desktop = Join-Path $directory 'Desktop'
        $null = New-Item -ItemType Directory -Force -Path $desktop
        $executable = Join-Path $directory 'Lasso.exe'
        & $compiler /nologo /target:winexe "/out:$executable" $source
        if ($LASTEXITCODE -ne 0) { throw 'Could not build test launcher.' }
        $session = [Microsoft.Deployment.WindowsInstaller.Installer]::OpenPackage($Msi, $false)
        try {
            $session['INSTALLDIR'] = $directory + '\'
            $session['DesktopFolder'] = $desktop + '\'
            $session['LASSO_DESKTOP_SHORTCUT'] = if ($shortcut) { '1' } else { '' }
            $session['LASSO_LAUNCH'] = if ($launch) { '1' } else { '' }
            if ([NativeInstallerAction]::Invoke($ActionsDll, $session.Handle) -ne 0) { throw 'Native completion action failed.' }
        } finally { $session.Dispose() }
        $linkPath = Join-Path $desktop 'Lasso.lnk'
        if ((Test-Path -LiteralPath $linkPath) -ne [bool]$shortcut) { throw "Wrong shortcut result for $shortcut/$launch" }
        if ($shortcut) {
            $shell = New-Object -ComObject WScript.Shell
            $link = $shell.CreateShortcut($linkPath)
            if ($link.TargetPath -ne $executable) { throw 'The shortcut points to the wrong launcher.' }
            [Runtime.InteropServices.Marshal]::FinalReleaseComObject($link) | Out-Null
            [Runtime.InteropServices.Marshal]::FinalReleaseComObject($shell) | Out-Null
        }
        $marker = Join-Path $directory 'launched.txt'
        for ($attempt = 0; $launch -and $attempt -lt 30 -and -not (Test-Path -LiteralPath $marker); $attempt++) { Start-Sleep -Milliseconds 100 }
        if ((Test-Path -LiteralPath $marker) -ne [bool]$launch) { throw "Wrong launch result for $shortcut/$launch" }
        Write-Output "Passed: desktop shortcut=$shortcut, launch=$launch"
    }
}
Write-Output 'Passed: Spanish language, success page, checkboxes, and uninstall cleanup.'
