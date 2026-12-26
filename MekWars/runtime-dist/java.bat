@echo off
rem Runs the Java that comes with MekWars, or the installed one if it is missing. The other scripts call this.
setlocal
set "MEKWARS_JAVA=%~dp0windows-x64\bin\java.exe"
if exist "%MEKWARS_JAVA%" goto run
set "MEKWARS_JAVA=java"
where java >nul 2>nul
if not errorlevel 1 goto run
echo Java was not found. Unpack MekWars again to restore the runtime folder, or install Java 21. 1>&2
exit /b 1
:run
"%MEKWARS_JAVA%" %*
exit /b %errorlevel%
