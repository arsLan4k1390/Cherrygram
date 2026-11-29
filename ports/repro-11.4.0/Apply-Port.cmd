@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "BASE=f7d7a9a77af2c556b66f5251dbb09e1a663b676f"
set "PATCH=%~dp0cherrygram-repro-11.4.0.patch"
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
if /i not "%PATCH_BLOB%"=="129d5adaa592102ad83b5a40e7f830464a36a493" goto :badPatch

git -C "%TARGET%" apply --reverse --check "%PATCH%" 2>nul
if not errorlevel 1 goto :already
git -C "%TARGET%" diff --cached --quiet --
if errorlevel 1 goto :staged
git -C "%TARGET%" apply --check --index "%PATCH%"
if errorlevel 1 goto :conflict
git -C "%TARGET%" apply --index "%PATCH%"
if errorlevel 1 goto :conflict
echo Port applied to "%TARGET%". Changes are staged, not committed. See README.ru.md for the build.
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
echo Expected: 486050 bytes, SHA-256: 10b6a350aec8e0a570ec35f94544c771aa4c554072977675f169c052dafc2c9c
echo See README.ru.md for recovery of a missing final newline.
exit /b 1
:staged
echo The index already contains changes. Use a fresh checkout to keep your work separate.
exit /b 1
:conflict
echo Git could not apply the complete port. Do not use --reject or reset your local changes.
exit /b 1
