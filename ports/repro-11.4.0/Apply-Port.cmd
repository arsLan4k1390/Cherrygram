@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "BASE=f7d7a9a77af2c556b66f5251dbb09e1a663b676f"
set "PATCH=%~dp0cherrygram-repro-11.4.0.patch"
set "FIX=%~dp0message-menu-keyboard-fix.patch"
set "TARGET=%~1"
if not defined TARGET set "TARGET=%USERPROFILE%\Downloads\Cherrygram-repro"
if not exist "%PATCH%" goto :missingPatch
if not exist "%TARGET%\settings.gradle" goto :wrongBase
if not exist "%TARGET%\.git" goto :wrongBase
set "HEAD_ID="
for /f "delims=" %%i in ('git -C "%TARGET%" rev-parse --verify HEAD') do set "HEAD_ID=%%i"
if /i not "%HEAD_ID%"=="%BASE%" goto :wrongBase

rem Check raw bytes, independent of core.autocrlf, before treating a failure as a source conflict.
set "PATCH_BLOB="
for /f "delims=" %%i in ('git -C "%TARGET%" hash-object --no-filters "%PATCH%"') do set "PATCH_BLOB=%%i"
if /i not "%PATCH_BLOB%"=="2ae8f6edaa8eefbf8670c280c815520b4f7904e6" goto :badPatch

git -C "%TARGET%" apply --reverse --check "%PATCH%" 2>nul
if not errorlevel 1 goto :installed
git -C "%TARGET%" diff --cached --quiet --
if errorlevel 1 goto :staged
git -C "%TARGET%" apply --check --index "%PATCH%"
if errorlevel 1 goto :conflict
git -C "%TARGET%" apply --index "%PATCH%"
if errorlevel 1 goto :conflict
echo Port applied to "%TARGET%". Changes are staged, not committed. See README.ru.md for the build.
exit /b 0

:installed
rem The fixed full patch omits two bad hunks, so it also reverse-checks on the original port.
if not exist "%FIX%" goto :badFix
set "FIX_BLOB="
for /f "delims=" %%i in ('git -C "%TARGET%" hash-object --no-filters "%FIX%"') do set "FIX_BLOB=%%i"
if /i not "%FIX_BLOB%"=="7a9608788eb33a725b8094bcef6c97a83bca57a4" goto :badFix
git -C "%TARGET%" apply --reverse --check "%FIX%" 2>nul
if not errorlevel 1 goto :already
git -C "%TARGET%" apply --check --index "%FIX%"
if errorlevel 1 goto :fixConflict
git -C "%TARGET%" apply --index "%FIX%"
if errorlevel 1 goto :fixConflict
echo Updated the installed port in "%TARGET%". Two ChatActivity keyboard lines were fixed and staged.
exit /b 0

:already
echo This port is already present in "%TARGET%". Nothing was changed.
exit /b 0
:wrongBase
echo Expected the root of Cherrygram main_Reproducible_Builds at %BASE%.
echo Pass the path to that checkout as the first argument. Do not use the 11.6.0 tree.
exit /b 1
:missingPatch
echo Extract the patch and this script into the same directory.
exit /b 1
:badPatch
echo Cannot verify the patch file. No changes were applied to the checkout.
echo Extract cherrygram-repro-11.4.0.patch from the ZIP again. Do not copy its text from the viewer.
echo Expected: 484312 bytes, SHA-256: ea6ed723082990f1cd9d30fd1b9144e9d221709e6b4185c69d9da429ecb9013d
echo See README.ru.md for recovery of a missing final newline.
exit /b 1
:badFix
echo Extract message-menu-keyboard-fix.patch from the same ZIP as this script.
exit /b 1
:fixConflict
echo Could not update ChatActivity. Check git status and keep your local edits. Do not reset the checkout.
exit /b 1
:staged
echo The index already contains changes. Use a fresh checkout to keep your work separate.
exit /b 1
:conflict
echo Git could not apply the complete port. Do not use --reject or reset your local changes.
exit /b 1
