# Optional: import literal API values from the previous public reproducible-build checkout.
# Reads the old file as text. No evaluation, logging of credentials or writes to the old checkout.
[CmdletBinding()]
param([string]$PreviousCheckout = (Join-Path $env:USERPROFILE 'Downloads\Cherrygram-repro'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$templatePath = Join-Path $root 'TMessagesProj\src\apiExample\TelegramApi.kt'
if (!(Test-Path -LiteralPath $templatePath -PathType Leaf)) {
    throw 'Run the copy of this script inside the new 11.6 source checkout. No files changed.'
}
$targetDir = Join-Path $root 'TMessagesProj\src\apiLocal'
$target = Join-Path $targetDir 'TelegramApi.kt'
if (Test-Path -LiteralPath $target) { throw 'Local TelegramApi.kt already exists. No files changed.' }
$source = Join-Path $PreviousCheckout 'TMessagesProj\src\main\java\uz\unnarsx\cherrygram\Extra.kt'
$text = [System.IO.File]::ReadAllText($source)
$idMatch = [regex]::Match($text, '(?m)^\s*fun\s+getAppID\(\)\s*:\s*Int\s*\{\s*return\s+([1-9][0-9]{0,9})\s*\}')
$hashMatch = [regex]::Match($text, '(?m)^\s*fun\s+getAppHash\(\)\s*:\s*String\s*\{\s*return\s+"([0-9a-fA-F]{32})"\s*\}')
if (!$idMatch.Success -or !$hashMatch.Success -or [long]$idMatch.Groups[1].Value -gt [int]::MaxValue) {
    throw 'No valid literal Telegram API pair in the old Extra.kt. See README.ru.md. No files changed.'
}
$template = [IO.File]::ReadAllText($templatePath)
if (!$template.Contains('return 0') -or !$template.Contains('return ""')) { throw 'Unexpected public template. No files changed.' }
$local = $template.Replace('return 0', ('return ' + $idMatch.Groups[1].Value)).Replace('return ""', ('return "' + $hashMatch.Groups[1].Value + '"'))
$bytes = [Text.Encoding]::ASCII.GetBytes($local)
[void][IO.Directory]::CreateDirectory($targetDir)
$file = [IO.File]::Open($target, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write, [IO.FileShare]::None)
try { $file.Write($bytes, 0, $bytes.Length) } finally { $file.Dispose() }
Write-Host 'Created local TMessagesProj\src\apiLocal\TelegramApi.kt. Your previous checkout has not been changed.'
