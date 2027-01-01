param(
    [Parameter(Mandatory=$true)][string]$UnityExe
)
$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not (Test-Path -LiteralPath $UnityExe -PathType Leaf)) {
    throw "Unity.exe not found. Install Unity 2022.3 LTS with Android Build Support, SDK/NDK and OpenJDK."
}
$BuildDir = Join-Path $Root 'Builds'
New-Item -ItemType Directory -Path $BuildDir -Force | Out-Null
$APK = Join-Path $BuildDir 'IronRift-v0.1.0.apk'
$Checksum = "$APK.sha256"
$Log = Join-Path $BuildDir 'android-build.log'
# Avoid stale artifacts being mistaken for a successful build.
if (Test-Path $APK) { Move-Item $APK "$APK.previous" -Force }
if (Test-Path $Checksum) { Remove-Item $Checksum }
$argsList = @('-batchmode','-quit','-projectPath',"`"$Root`"",'-buildTarget','Android','-executeMethod','IronRift.Editor.IronRiftBuild.BuildAndroid','-logFile',"`"$Log`"")
$Process = Start-Process -FilePath $UnityExe -ArgumentList $argsList -Wait -PassThru
if ($Process.ExitCode -ne 0 -or -not (Test-Path -LiteralPath $APK -PathType Leaf)) {
    throw "Unity build did not produce a new APK. Review $Log"
}
$hash = (Get-FileHash -Path $APK -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  IronRift-v0.1.0.apk" | Set-Content -Path $Checksum -Encoding Ascii
Write-Host "APK: $APK"
Write-Host "SHA256: $hash"
Write-Host "Install and verify on Android before publishing to GitHub Releases."
