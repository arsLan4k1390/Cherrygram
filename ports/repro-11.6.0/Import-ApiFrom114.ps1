# Optional: import literal API values from the previous public reproducible-build checkout.
# Reads the old file as text. No evaluation, logging of credentials or writes to the old checkout.
[CmdletBinding()]
param([string]$PreviousCheckout = (Join-Path $env:USERPROFILE 'Downloads\Cherrygram-repro'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$buildFile = Join-Path $root 'TMessagesProj\build.gradle'
if (!(Test-Path -LiteralPath $buildFile -PathType Leaf) -or
    !([IO.File]::ReadAllText($buildFile).Contains("rootProject.file('cherrygram-api.properties')"))) {
    throw 'Run the copy of this script inside the new 11.6 source checkout. No files changed.'
}
$target = Join-Path $root 'cherrygram-api.properties'
if (Test-Path -LiteralPath $target) { throw 'cherrygram-api.properties already exists. No files changed.' }
$source = Join-Path $PreviousCheckout 'TMessagesProj\src\main\java\uz\unnarsx\cherrygram\Extra.kt'
$text = [System.IO.File]::ReadAllText($source)
$idMatch = [regex]::Match($text, '(?m)^\s*fun\s+getAppID\(\)\s*:\s*Int\s*\{\s*return\s+([1-9][0-9]{0,9})\s*\}')
$hashMatch = [regex]::Match($text, '(?m)^\s*fun\s+getAppHash\(\)\s*:\s*String\s*\{\s*return\s+"([0-9a-fA-F]{32})"\s*\}')
if (!$idMatch.Success -or !$hashMatch.Success -or [long]$idMatch.Groups[1].Value -gt [int]::MaxValue) {
    throw 'No valid literal Telegram API pair in the old Extra.kt. See README.ru.md. No files changed.'
}
$bytes = [Text.Encoding]::ASCII.GetBytes("api_id=$($idMatch.Groups[1].Value)`r`napi_hash=$($hashMatch.Groups[1].Value)`r`n")
$file = [IO.File]::Open($target, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write, [IO.FileShare]::None)
try { $file.Write($bytes, 0, $bytes.Length) } finally { $file.Dispose() }
Write-Host 'Created local cherrygram-api.properties. Your previous checkout has not been changed.'
